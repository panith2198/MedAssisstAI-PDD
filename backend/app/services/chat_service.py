import uuid
import asyncio
import json
from typing import Optional, List, Dict, Any, AsyncIterator
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from sqlalchemy import update, func, delete
from sqlalchemy.orm import selectinload
from fastapi import HTTPException, status

from app.schemas.chat import (
    ChatMessageRequest, ChatMessageResponse, ContextTypeEnum, MessageRoleEnum,
    ConversationCreateRequest, ConversationCreateResponse, ChatMessageRequestV2,
    ChatMessageSource, ChatMessageResponseV2, ConversationMessageItem,
    ConversationMessageHistoryResponse, ConversationListResponse, ConversationListItem
)
from app.models.conversation import Conversation, Message
from app.models.lab_report import LabReport, LabBiomarker
from app.models.symptom import SymptomCheck
from app.ai.engine import ai_engine
from app.rag.retriever import Retriever
from app.rag.reranker import Reranker
from app.rag.query_preprocessor import QueryPreprocessor
from app.rag.context_assembler import ContextAssembler
from app.services.translation_service import TranslationService
from app.utils.logger import logger
from app.utils.file_utils import clean_source_path


class ChatService:
    @staticmethod
    async def create_conversation(
        db: AsyncSession,
        user_id: int,
        payload: ConversationCreateRequest
    ) -> ConversationCreateResponse:
        """
        Creates a new conversation session, resolving the reference UUID to integer primary keys.
        """
        resolved_ref_id = None
        if payload.reference_id:
            if payload.context_type == ContextTypeEnum.lab:
                report_q = select(LabReport.id).where(
                    LabReport.uuid == payload.reference_id,
                    LabReport.user_id == user_id,
                    LabReport.is_deleted == False
                )
                res = await db.execute(report_q)
                resolved_ref_id = res.scalar_one_or_none()
                if not resolved_ref_id:
                    logger.warning("linked_lab_report_not_found_falling_back", reference_id=payload.reference_id)
            elif payload.context_type == ContextTypeEnum.symptom:
                symptom_q = select(SymptomCheck.id).where(
                    SymptomCheck.uuid == payload.reference_id,
                    SymptomCheck.user_id == user_id
                )
                res = await db.execute(symptom_q)
                resolved_ref_id = res.scalar_one_or_none()
                if not resolved_ref_id:
                    logger.warning("linked_symptom_check_not_found_falling_back", reference_id=payload.reference_id)

        conv_uuid = str(uuid.uuid4())
        new_conv = Conversation(
            uuid=conv_uuid,
            user_id=user_id,
            title=payload.title or f"Conversation {payload.context_type.value}",
            context_type=payload.context_type.value,
            reference_id=resolved_ref_id,
            message_count=0,
            is_archived=False
        )
        db.add(new_conv)
        await db.commit()
        await db.refresh(new_conv)

        logger.info("conversation_session_created", uuid=conv_uuid, context_type=payload.context_type.value)
        return ConversationCreateResponse(
            conversation_id=conv_uuid,
            created_at=new_conv.created_at
        )

    @staticmethod
    async def _execute_chat_logic(
        db: AsyncSession,
        user_id: int,
        conversation: Conversation,
        content: str,
        language: str
    ) -> tuple[Message, Message, List[ChatMessageSource]]:
        """
        Internal shared helper containing query preprocessing, safety audits,
        RAG retrieval, reranking, and AI message generation.
        """
        # 1. Detect language and translate query to English if needed
        from app.models.user import User
        query_user = select(User.preferred_lang).where(User.id == user_id)
        res_user = await db.execute(query_user)
        user_lang = res_user.scalar_one_or_none() or "en"

        message_lang = language
        if not message_lang or message_lang == "en":
            message_lang = user_lang

        detected_lang = await TranslationService.detect_language(content)
        if detected_lang != "en":
            message_lang = detected_lang

        translated_query = content
        if message_lang != "en":
            translated_query = await TranslationService.translate(content, target_lang="en", source_lang=message_lang)

        # 2. Check Safety
        preprocessor = QueryPreprocessor()
        prep_res = preprocessor.preprocess(translated_query)
        if not prep_res.is_safe:
            logger.warning("chat_message_aborted_safety_violation", user_id=user_id, conversation_id=conversation.id)
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Your message was flagged by our safety system."
            )

        # 3. Retrieve chat memory (last 10 turns)
        history_query = (
            select(Message)
            .where(Message.conversation_id == conversation.id)
            .order_by(Message.created_at.asc())
            .limit(10)
        )
        history_res = await db.execute(history_query)
        history_records = history_res.scalars().all()
        
        history_text = ""
        for h_msg in history_records:
            role_label = "User" if h_msg.role == MessageRoleEnum.user.value else "Assistant"
            history_text += f"{role_label}: {h_msg.content}\n"

        # 4. Load Associated Context (if linked to Lab Report)
        biomarkers_data = []
        patient_info = {}
        if conversation.context_type == ContextTypeEnum.lab.value and conversation.reference_id:
            report_query = select(LabReport).where(
                LabReport.id == conversation.reference_id,
                LabReport.user_id == user_id
            )
            report_res = await db.execute(report_query)
            report_record = report_res.scalar_one_or_none()
            if report_record:
                biomarkers_query = select(LabBiomarker).where(LabBiomarker.lab_report_id == report_record.id)
                biomarkers_res = await db.execute(biomarkers_query)
                biomarker_records = biomarkers_res.scalars().all()
                for b in biomarker_records:
                    biomarkers_data.append({
                        "name": b.name,
                        "value": float(b.value) if b.value is not None else None,
                        "unit": b.unit,
                        "reference_low": float(b.reference_low) if b.reference_low is not None else None,
                        "reference_high": float(b.reference_high) if b.reference_high is not None else None,
                        "status": b.status,
                        "flag": b.flag
                    })
                patient_info = {
                    "gender": "U",
                    "age": "N/A"
                }

        # 5. Retrieve & Rerank RAG Context
        collection_name = f"medical_{message_lang}" if message_lang in ["en", "hi", "te", "ar", "es", "fr", "de"] else "medical_en"
        _, raw_chunks = await Retriever.retrieve_detailed(
            query=prep_res.expanded_query,
            top_k=8,
            collection_name=collection_name
        )
        
        reranker = Reranker()
        ranked_chunks = reranker.rerank(
            query=prep_res.expanded_query,
            chunks=raw_chunks,
            top_k=4
        )

        # 6. Assemble Token Prompt
        assembler = ContextAssembler()
        assembled_prompt = await assembler.assemble(
            mode=conversation.context_type,
            chunks=ranked_chunks,
            question=prep_res.scrubbed_query,
            history=history_text if history_text else None,
            biomarkers=biomarkers_data if biomarkers_data else None,
            patient_info=patient_info if patient_info else None
        )

        # 7. AI generation
        system_prompt = (
            "You are MedAssistAI, a highly qualified clinical chatbot assistant. "
            "Help the user interpret their queries and lab results. "
            "Reference the provided context guidelines carefully. "
            "Do not prescribe medications. Remain empathetic, informative, and medically cautious."
        )

        messages = [{"role": "user", "content": assembled_prompt.text}]
        reply, model_used = await ai_engine.generate_chat(
            messages=messages,
            system_prompt=system_prompt
        )

        if message_lang != "en":
            reply = await TranslationService.translate(reply, target_lang=message_lang, source_lang="en")

        # 8. Persist User and Assistant Messages
        user_msg = Message(
            uuid=str(uuid.uuid4()),
            conversation_id=conversation.id,
            role=MessageRoleEnum.user.value,
            content=content,
            language=message_lang
        )
        
        chunk_ids = [c.get("id") if isinstance(c, dict) else getattr(c, "id", "unknown") for c in ranked_chunks]
        assistant_msg = Message(
            uuid=str(uuid.uuid4()),
            conversation_id=conversation.id,
            role=MessageRoleEnum.assistant.value,
            content=reply,
            language=message_lang,
            rag_chunks_used=chunk_ids,
            token_count=len(reply) // 4
        )
        db.add(user_msg)
        db.add(assistant_msg)
        
        conversation.message_count = (conversation.message_count or 0) + 2
        await db.commit()
        await db.refresh(conversation)

        # Map sources
        sources_list = []
        seen_chunks = set()
        for c in ranked_chunks:
            cid = c.get("id", "unknown")
            if cid in seen_chunks:
                continue
            seen_chunks.add(cid)
            raw_title = c.get("metadata", {}).get("source") or c.get("metadata", {}).get("title") or "Medical Guideline"
            title = clean_source_path(raw_title)
            sources_list.append(ChatMessageSource(title=title, chunk_id=cid))

        return user_msg, assistant_msg, sources_list

    @staticmethod
    async def respond_to_message_v2(
        db: AsyncSession,
        user_id: int,
        conversation_uuid: str,
        payload: ChatMessageRequestV2
    ) -> ChatMessageResponseV2:
        """
        Sends a message and returns the full AI response along with RAG sources.
        """
        query = select(Conversation).where(
            Conversation.uuid == conversation_uuid,
            Conversation.user_id == user_id
        )
        res = await db.execute(query)
        conversation = res.scalar_one_or_none()
        if not conversation:
            logger.warning("conversation_not_found_auto_creating", uuid=conversation_uuid)
            conversation = Conversation(
                uuid=conversation_uuid,
                user_id=user_id,
                title="General Chat",
                context_type="general",
                reference_id=None,
                message_count=0,
                is_archived=False
            )
            db.add(conversation)
            await db.commit()
            await db.refresh(conversation)

        _, assistant_msg, sources = await ChatService._execute_chat_logic(
            db, user_id, conversation, payload.content, payload.language
        )

        return ChatMessageResponseV2(
            message_id=assistant_msg.uuid,
            role="assistant",
            content=assistant_msg.content,
            sources=sources
        )

    @staticmethod
    async def respond_to_message_stream(
        db: AsyncSession,
        user_id: int,
        conversation_uuid: str,
        payload: ChatMessageRequestV2
    ) -> AsyncIterator[str]:
        """
        Generator yielding Server-Sent Events (SSE) chunks for real-time output stream.
        """
        query = select(Conversation).where(
            Conversation.uuid == conversation_uuid,
            Conversation.user_id == user_id
        )
        res = await db.execute(query)
        conversation = res.scalar_one_or_none()
        if not conversation:
            logger.warning("conversation_not_found_auto_creating", uuid=conversation_uuid)
            conversation = Conversation(
                uuid=conversation_uuid,
                user_id=user_id,
                title="General Chat",
                context_type="general",
                reference_id=None,
                message_count=0,
                is_archived=False
            )
            db.add(conversation)
            await db.commit()
            await db.refresh(conversation)

        # Execute chat analysis logic blockingly (to keep DB state clean)
        _, assistant_msg, sources = await ChatService._execute_chat_logic(
            db, user_id, conversation, payload.content, payload.language
        )

        # Yield metadata packet
        meta_event = {
            "message_id": assistant_msg.uuid,
            "role": "assistant",
            "content": "",
            "sources": [{"title": s.title, "chunk_id": s.chunk_id} for s in sources]
        }
        yield f"data: {json.dumps(meta_event)}\n\n"

        # Stream words/tokens
        reply_words = assistant_msg.content.split(" ")
        for i, word in enumerate(reply_words):
            chunk_content = word + (" " if i < len(reply_words) - 1 else "")
            yield f"data: {json.dumps({'content': chunk_content})}\n\n"
            await asyncio.sleep(0.01)

    @staticmethod
    async def get_conversations(db: AsyncSession, user_id: int) -> ConversationListResponse:
        """
        Retrieves all active (non-archived) conversations for a user.
        """
        query = select(Conversation).where(
            Conversation.user_id == user_id,
            Conversation.is_archived == False
        ).order_by(Conversation.updated_at.desc())
        
        result = await db.execute(query)
        conversations = result.scalars().all()
        
        items = [
            ConversationListItem(
                conversation_id=c.uuid,
                title=c.title or "General Chat",
                context_type=c.context_type,
                reference_id=c.reference_id,
                message_count=c.message_count or 0,
                created_at=c.created_at,
                updated_at=c.updated_at
            )
            for c in conversations
        ]
        
        return ConversationListResponse(conversations=items)

    @staticmethod
    async def get_conversation_messages(
        db: AsyncSession,
        user_id: int,
        conversation_uuid: str
    ) -> ConversationMessageHistoryResponse:
        """
        Retrieves the complete message history for a conversation session.
        """
        conv_q = select(Conversation).where(
            Conversation.uuid == conversation_uuid,
            Conversation.user_id == user_id
        )
        res = await db.execute(conv_q)
        conversation = res.scalar_one_or_none()
        if not conversation:
            logger.warning("conversation_not_found_auto_creating", uuid=conversation_uuid)
            conversation = Conversation(
                uuid=conversation_uuid,
                user_id=user_id,
                title="General Chat",
                context_type="general",
                reference_id=None,
                message_count=0,
                is_archived=False
            )
            db.add(conversation)
            await db.commit()
            await db.refresh(conversation)

        # Total Count
        count_q = select(func.count(Message.id)).where(Message.conversation_id == conversation.id)
        count_res = await db.execute(count_q)
        total = count_res.scalar_one()

        # Messages query sorted by created_at asc
        msg_q = select(Message).where(Message.conversation_id == conversation.id).order_by(Message.created_at.asc())
        msg_res = await db.execute(msg_q)
        messages = msg_res.scalars().all()

        items = []
        for m in messages:
            sources_mapped = []
            if m.rag_chunks_used:
                try:
                    chunk_ids = m.rag_chunks_used
                    if isinstance(chunk_ids, str):
                        chunk_ids = json.loads(chunk_ids)
                    if isinstance(chunk_ids, list):
                        seen = set()
                        for cid in chunk_ids:
                            if not cid or cid in seen:
                                continue
                            seen.add(cid)
                            
                            if cid.startswith("guide_biomarker_"):
                                title = f"Biomarker Ref: {cid[16:].replace('_', ' ').title()}"
                            elif cid.startswith("guide_"):
                                title = f"Clinical Guideline: {cid[6:].replace('_', ' ').title()}"
                            elif cid.startswith("icd_"):
                                title = f"ICD-10 Code: {cid[4:].replace('_', '.').upper()}"
                            elif "\\" in cid or "/" in cid or cid.endswith((".txt", ".md", ".pdf", ".json", ".csv")):
                                title = clean_source_path(cid)
                            else:
                                title = clean_source_path(f"Reference: {cid}")
                                
                            sources_mapped.append(
                                ChatMessageSource(title=title, chunk_id=cid)
                            )
                except Exception as ex:
                    logger.warning("failed_to_parse_stored_rag_chunks", error=str(ex))
            
            items.append(
                ConversationMessageItem(
                    message_id=m.uuid or f"msg-legacy-{m.id}",
                    role=m.role,
                    content=m.content,
                    language=m.language,
                    created_at=m.created_at,
                    sources=sources_mapped
                )
            )

        return ConversationMessageHistoryResponse(messages=items, total=total)


    # Keep old response_to_message method for backward compatibility
    @staticmethod
    async def respond_to_message(db: AsyncSession, user_id: int, request: ChatMessageRequest) -> ChatMessageResponse:
        """Legacy response method."""
        payload = ChatMessageRequestV2(content=request.message, language=None)
        
        # Load conversation
        conversation = None
        if request.conversation_id:
            query = select(Conversation).where(
                Conversation.id == request.conversation_id,
                Conversation.user_id == user_id
            )
            result = await db.execute(query)
            conversation = result.scalar_one_or_none()
            if not conversation:
                raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Conversation not found")
        else:
            title_text = request.message[:50] + "..." if len(request.message) > 50 else request.message
            conversation = Conversation(
                uuid=str(uuid.uuid4()),
                user_id=user_id,
                title=title_text,
                context_type=ContextTypeEnum.general.value,
                reference_id=None,
                message_count=0,
                is_archived=False
            )
            db.add(conversation)
            await db.flush()

        _, assistant_msg, sources = await ChatService._execute_chat_logic(
            db, user_id, conversation, payload.content, payload.language
        )

        return ChatMessageResponse(
            conversation_id=conversation.id,
            reply=assistant_msg.content,
            language=assistant_msg.language,
            rag_chunks_used=assistant_msg.rag_chunks_used or [],
            token_count=assistant_msg.token_count
        )

    @staticmethod
    async def delete_conversation(
        db: AsyncSession,
        user_id: int,
        conversation_uuid: str
    ) -> None:
        """Deletes a conversation session and all its messages."""
        query = select(Conversation).where(
            Conversation.uuid == conversation_uuid,
            Conversation.user_id == user_id
        )
        res = await db.execute(query)
        conversation = res.scalar_one_or_none()
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        await db.delete(conversation)
        await db.commit()

    @staticmethod
    async def clear_conversation_messages(
        db: AsyncSession,
        user_id: int,
        conversation_uuid: str
    ) -> None:
        """Deletes all messages inside a conversation session."""
        query = select(Conversation).where(
            Conversation.uuid == conversation_uuid,
            Conversation.user_id == user_id
        )
        res = await db.execute(query)
        conversation = res.scalar_one_or_none()
        if not conversation:
            raise HTTPException(status_code=404, detail="Conversation not found")
        
        delete_q = delete(Message).where(Message.conversation_id == conversation.id)
        await db.execute(delete_q)
        
        conversation.message_count = 0
        await db.commit()
