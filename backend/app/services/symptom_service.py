import json
import re
import uuid
import time
from typing import Dict, Any, List, Optional
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from fastapi import HTTPException, status

from app.schemas.symptom import (
    SymptomAnalyzeRequest, SymptomAnalyzeResponse, UrgencyLevelEnum,
    SymptomCheckerAnalyzeRequest, SymptomCheckerAnalyzeResponse,
    SymptomHistoryResponse, SymptomCheckerIdentified, SymptomCheckerDifferential
)
from app.models.symptom import SymptomCheck
from app.ai.engine import ai_engine
from app.rag.retriever import Retriever
from app.rag.reranker import Reranker
from app.rag.query_preprocessor import QueryPreprocessor
from app.rag.context_assembler import ContextAssembler
from app.services.translation_service import TranslationService
from app.utils.logger import logger

def extract_json_payload(text: str) -> Dict[str, Any]:
    """Helper to robustly extract JSON objects from LLM response text, stripping markdown wrappers."""
    cleaned = text.strip()
    try:
        return json.loads(cleaned)
    except json.JSONDecodeError:
        pass

    # Match standard markdown JSON code blocks
    block_match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", cleaned, re.DOTALL)
    if block_match:
        try:
            return json.loads(block_match.group(1).strip())
        except json.JSONDecodeError:
            pass

    # Match first '{' and last '}'
    first_brace = cleaned.find("{")
    last_brace = cleaned.rfind("}")
    if first_brace != -1 and last_brace != -1 and last_brace > first_brace:
        try:
            return json.loads(cleaned[first_brace:last_brace+1].strip())
        except json.JSONDecodeError:
            pass

    raise ValueError("Failed to extract JSON object from LLM response")


def _map_to_new_response(check: SymptomCheck) -> SymptomCheckerAnalyzeResponse:
    """Helper to parse a SymptomCheck DB model into the structured SymptomCheckerAnalyzeResponse."""
    try:
        # Try loading translated JSON from raw field
        data = json.loads(check.ai_response_raw)
        if isinstance(data, dict) and "urgency" in data:
            return SymptomCheckerAnalyzeResponse(
                check_id=check.uuid,
                text=check.input_text,
                created_at=check.created_at,
                urgency=data.get("urgency", check.urgency_level),
                urgency_reason=data.get("urgency_reason", "Evaluation recommended."),
                symptoms_identified=[
                    SymptomCheckerIdentified(
                        name=s.get("name", "Unknown"),
                        icd10=s.get("icd10", "R50.9")
                    ) for s in data.get("symptoms_identified", [])
                ],
                differential_diagnoses=[
                    SymptomCheckerDifferential(
                        condition=d.get("condition", "Unknown"),
                        probability=d.get("probability", "moderate"),
                        icd10=d.get("icd10", "B34.9")
                    ) for d in data.get("differential_diagnoses", [])
                ],
                advice=data.get("advice", check.advice),
                when_to_seek_care=data.get("when_to_seek_care", "Consult your doctor."),
                disclaimer=data.get("disclaimer", "This is not a medical diagnosis."),
                response_language=data.get("response_language", check.input_language)
            )
    except Exception:
        pass

    # Fallback to column values
    symptoms_mapped = []
    if check.symptoms_extracted:
        for s in check.symptoms_extracted:
            if isinstance(s, dict):
                symptoms_mapped.append(
                    SymptomCheckerIdentified(
                        name=s.get("name", "Unknown"),
                        icd10=s.get("icd10", "R50.9")
                    )
                )

    diffs_mapped = []
    if check.differential_diagnoses:
        for d in check.differential_diagnoses:
            if isinstance(d, dict):
                diffs_mapped.append(
                    SymptomCheckerDifferential(
                        condition=d.get("condition", d.get("diagnosis", "Unknown")),
                        probability=d.get("probability", "moderate"),
                        icd10=d.get("icd10", "B34.9")
                    )
                )

    return SymptomCheckerAnalyzeResponse(
        check_id=check.uuid,
        text=check.input_text,
        created_at=check.created_at,
        urgency=check.urgency_level,
        urgency_reason="Based on general clinical rules.",
        symptoms_identified=symptoms_mapped,
        differential_diagnoses=diffs_mapped,
        advice=check.advice,
        when_to_seek_care="Consult a medical provider if symptoms persist.",
        disclaimer="This is not a medical diagnosis. Consult a qualified physician.",
        response_language=check.input_language
    )


class SymptomService:
    @staticmethod
    async def analyze_symptoms(db: AsyncSession, user_id: int, request: SymptomAnalyzeRequest) -> SymptomAnalyzeResponse:
        """
        Orchestrates the symptom interpretation pipeline:
        1. Language detection & forward translation to English (for RAG and AI accuracy).
        2. Query preprocessing (PiI scrubbing, safety filters, spell-check, query expansion).
        3. RAG guideline chunk retrieval from ChromaDB collection.
        4. Re-ranking of guidelines to select the top candidates.
        5. Token-budgeted prompt compilation.
        6. Dual-mode AI inference with automatic local fallback.
        7. Reverse translation of the advice & summary back to the patient's language.
        8. Transaction-safe persistence of analysis state.
        """
        start_time = time.perf_counter()
        
        # 1. Language Detection & Forward Translation
        input_lang = await TranslationService.detect_language(request.input_text)
        if input_lang != "en":
            translated_text = await TranslationService.translate(request.input_text, target_lang="en", source_lang=input_lang)
            logger.info("symptom_input_translated_to_english", original_lang=input_lang)
        else:
            translated_text = request.input_text

        # 2. Query Preprocessing
        preprocessor = QueryPreprocessor()
        prep_res = preprocessor.preprocess(translated_text)
        
        if not prep_res.is_safe:
            logger.warning("symptom_analysis_aborted_safety_violation", user_id=user_id)
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Your query was flagged by the medical safety filters."
            )

        # 3. Retrieve Guidelines from ChromaDB
        collection_name = f"medical_{input_lang}" if input_lang in ["en", "hi", "te", "ar", "es", "fr", "de"] else "medical_en"
        _, raw_chunks = await Retriever.retrieve_detailed(
            query=prep_res.expanded_query,
            top_k=10,
            collection_name=collection_name
        )

        # 4. Re-rank Candidate Chunks
        reranker = Reranker()
        ranked_chunks = reranker.rerank(
            query=prep_res.expanded_query,
            chunks=raw_chunks,
            top_k=5
        )

        # 5. Assemble Context Prompt
        assembler = ContextAssembler()
        assembled_prompt = await assembler.assemble(
            mode="general",
            chunks=ranked_chunks,
            question=prep_res.scrubbed_query
        )

        # Append structured instructions to force JSON outputs
        system_instruction = (
            "You are a clinical diagnosis parser. You must evaluate the patient's symptoms against the reference guidelines and respond in valid JSON format ONLY.\n"
            "Format your JSON output with these keys:\n"
            "{\n"
            '  "summary": "Plain-language summary of findings.",\n'
            '  "symptoms_extracted": [{"name": "symptom name", "severity": "mild/moderate/severe", "duration_days": 3}],\n'
            '  "differential_diagnoses": [{"diagnosis": "name", "confidence_score": 0.85, "clinical_rationale": "reasoning"}],\n'
            '  "urgency_level": "low" | "medium" | "high" | "emergency",\n'
            '  "advice": "Actionable healthcare advice and first-aid recommendations."\n'
            "}"
        )

        # 6. Execute AI Inference
        messages = [{"role": "user", "content": assembled_prompt.text}]
        ai_response_raw, model_used = await ai_engine.generate_chat(
            messages=messages,
            system_prompt=system_instruction
        )

        # Extract and parse structured JSON payload
        try:
            structured_data = extract_json_payload(ai_response_raw)
        except ValueError as parse_err:
            logger.error("llm_json_payload_extraction_failed_applying_degraded_fallback", error=str(parse_err))
            structured_data = {
                "summary": "AI generated symptom interpretation is complete.",
                "symptoms_extracted": [{"name": "unclassified", "severity": "moderate", "duration_days": 1}],
                "differential_diagnoses": [{"diagnosis": "General malaise", "confidence_score": 0.50, "clinical_rationale": "Could not extract diagnoses"}],
                "urgency_level": "medium",
                "advice": ai_response_raw
            }

        # 7. Reverse Translate Advice and Summary back to user's input language
        final_advice = structured_data.get("advice", "")
        final_summary = structured_data.get("summary", "")
        
        if input_lang != "en":
            final_advice = await TranslationService.translate(final_advice, target_lang=input_lang, source_lang="en")
            final_summary = await TranslationService.translate(final_summary, target_lang=input_lang, source_lang="en")
            logger.info("symptom_output_translated_back", target_lang=input_lang)

        # Calculate execution latency
        latency_ms = int((time.perf_counter() - start_time) * 1000)
        chunk_ids = [c.get("id") if isinstance(c, dict) else getattr(c, "id", "unknown") for c in ranked_chunks]

        # 8. Persist Analysis to Database
        db_uuid = str(uuid.uuid4())
        symptom_check = SymptomCheck(
            uuid=db_uuid,
            user_id=user_id,
            input_text=request.input_text,
            input_language=input_lang,
            translated_text=translated_text if input_lang != "en" else None,
            ai_response_raw=ai_response_raw,
            symptoms_extracted=structured_data.get("symptoms_extracted", []),
            differential_diagnoses=structured_data.get("differential_diagnoses", []),
            urgency_level=structured_data.get("urgency_level", "medium"),
            advice=final_advice,
            rag_chunks_used=chunk_ids,
            model_used=model_used,
            latency_ms=latency_ms
        )

        db.add(symptom_check)
        await db.commit()
        await db.refresh(symptom_check)

        logger.info("symptom_check_persisted", check_id=symptom_check.id, uuid=db_uuid, latency_ms=latency_ms)

        try:
            mapped_urgency = UrgencyLevelEnum(structured_data.get("urgency_level", "medium"))
        except ValueError:
            mapped_urgency = UrgencyLevelEnum.medium

        return SymptomAnalyzeResponse(
            id=symptom_check.id,
            uuid=symptom_check.uuid,
            user_id=symptom_check.user_id,
            input_text=symptom_check.input_text,
            input_language=symptom_check.input_language,
            translated_text=symptom_check.translated_text,
            symptoms_extracted=symptom_check.symptoms_extracted,
            differential_diagnoses=symptom_check.differential_diagnoses,
            urgency_level=mapped_urgency,
            advice=symptom_check.advice,
            rag_chunks_used=symptom_check.rag_chunks_used,
            model_used=symptom_check.model_used,
            latency_ms=symptom_check.latency_ms,
            created_at=symptom_check.created_at,
            updated_at=symptom_check.updated_at
        )

    @staticmethod
    async def analyze_symptoms_v2(
        db: AsyncSession,
        user_id: int,
        request: SymptomCheckerAnalyzeRequest
    ) -> SymptomCheckerAnalyzeResponse:
        """
        Orchestrates the symptom analysis pipeline v2:
        - Optional history context injection (reads last 3 checks).
        - Core retrieval, reranking, and context assembler.
        - Translates narrative outputs to requested language.
        - Returns structured SymptomCheckerAnalyzeResponse.
        """
        start_time = time.perf_counter()
        
        # 1. Detect language and translate query to English if needed
        input_lang = await TranslationService.detect_language(request.text)
        if input_lang != "en":
            translated_text = await TranslationService.translate(request.text, target_lang="en", source_lang=input_lang)
            logger.info("symptom_v2_input_translated_to_english", original_lang=input_lang)
        else:
            translated_text = request.text

        # 2. History context injection
        history_context = ""
        if request.include_history:
            query = select(SymptomCheck).where(SymptomCheck.user_id == user_id).order_by(SymptomCheck.created_at.desc()).limit(3)
            res = await db.execute(query)
            past_checks = res.scalars().all()
            if past_checks:
                history_items = []
                for pc in past_checks:
                    history_items.append(f"- Checked on {pc.created_at.strftime('%Y-%m-%d')}: '{pc.input_text}' (Urgency: {pc.urgency_level})")
                history_context = "\nPatient's recent symptom history:\n" + "\n".join(history_items) + "\n"
                logger.info("symptom_v2_history_context_injected", count=len(past_checks))

        # 3. Query Preprocessing
        preprocessor = QueryPreprocessor()
        prep_res = preprocessor.preprocess(translated_text)
        
        if not prep_res.is_safe:
            logger.warning("symptom_v2_analysis_aborted_safety_violation", user_id=user_id)
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Your query was flagged by the medical safety filters."
            )

        # 4. Retrieve Guidelines from ChromaDB
        collection_name = f"medical_{input_lang}" if input_lang in ["en", "hi", "te", "ar", "es", "fr", "de"] else "medical_en"
        _, raw_chunks = await Retriever.retrieve_detailed(
            query=prep_res.expanded_query,
            top_k=10,
            collection_name=collection_name
        )

        # 5. Re-rank Candidate Chunks
        reranker = Reranker()
        ranked_chunks = reranker.rerank(
            query=prep_res.expanded_query,
            chunks=raw_chunks,
            top_k=5
        )

        # 6. Assemble Context Prompt
        assembler = ContextAssembler()
        assembled_prompt = await assembler.assemble(
            mode="general",
            chunks=ranked_chunks,
            question=prep_res.expanded_query + (f" (Note: {history_context})" if history_context else "")
        )

        # Append structured instructions to force the spec JSON output
        system_instruction = (
            "You are a clinical diagnosis parser. You must evaluate the patient's symptoms against the reference guidelines and respond in valid JSON format ONLY.\n"
            "Format your JSON output with these keys:\n"
            "{\n"
            '  "urgency": "low" | "medium" | "high" | "emergency",\n'
            '  "urgency_reason": "Provide a brief clinical reasoning for the urgency assessment.",\n'
            '  "symptoms_identified": [{"name": "Headache", "icd10": "R51"}],\n'
            '  "differential_diagnoses": [{"condition": "Viral Fever", "probability": "high"|"moderate"|"low", "icd10": "B34.9"}],\n'
            '  "advice": "Rest and hydration advised. Consult doctor if fever exceeds 103°F.",\n'
            '  "when_to_seek_care": "Guidance on when to seek immediate medical care.",\n'
            '  "disclaimer": "Medical disclaimer statement."\n'
            "}"
        )

        # 7. Execute AI Inference
        messages = [{"role": "user", "content": assembled_prompt.text}]
        ai_response_raw, model_used = await ai_engine.generate_chat(
            messages=messages,
            system_prompt=system_instruction
        )

        # Parse JSON
        try:
            structured_data = extract_json_payload(ai_response_raw)
        except ValueError as parse_err:
            logger.error("symptom_v2_llm_json_failed_applying_degraded_fallback", error=str(parse_err))
            structured_data = {
                "urgency": "medium",
                "urgency_reason": "Failed to parse structured LLM response.",
                "symptoms_identified": [{"name": "unclassified", "icd10": "R50.9"}],
                "differential_diagnoses": [{"condition": "General malaise", "probability": "moderate", "icd10": "B34.9"}],
                "advice": ai_response_raw,
                "when_to_seek_care": "Immediately if symptoms worsen.",
                "disclaimer": "This is not a medical diagnosis. Consult a qualified physician."
            }

        # Override urgency if urgency check is disabled
        if not request.urgency_check:
            structured_data["urgency"] = "low"
            structured_data["urgency_reason"] = "Urgency check not requested."

        # 8. Translation of narrative values to target language
        target_lang = request.language
        
        # If 'auto' is selected, use the detected input language
        if target_lang == "auto":
            target_lang = input_lang
        
        # Default target_lang to the user's preferred language if 'en' is requested
        from app.models.user import User
        query_user = select(User.preferred_lang).where(User.id == user_id)
        res_user = await db.execute(query_user)
        user_lang = res_user.scalar_one_or_none() or "en"
        
        if target_lang == "en" and user_lang != "en":
            target_lang = user_lang

        # If the input text is in a non-English language but English was left selected,
        # fallback to translating the response to the user's detected input language for a professional clinical experience.
        if input_lang != "en" and target_lang == "en":
            target_lang = input_lang

        if target_lang != "en":
            for key in ["urgency_reason", "advice", "when_to_seek_care", "disclaimer"]:
                val = structured_data.get(key)
                if val:
                    structured_data[key] = await TranslationService.translate(val, target_lang=target_lang, source_lang="en")
            
            for s in structured_data.get("symptoms_identified", []):
                s["name"] = await TranslationService.translate(s["name"], target_lang=target_lang, source_lang="en")
            for d in structured_data.get("differential_diagnoses", []):
                d["condition"] = await TranslationService.translate(d["condition"], target_lang=target_lang, source_lang="en")

            logger.info("symptom_v2_response_translated_successfully", target_lang=target_lang)

        # Re-inject language code
        structured_data["response_language"] = target_lang

        # Calculate latency
        latency_ms = int((time.perf_counter() - start_time) * 1000)
        chunk_ids = [c.get("id") if isinstance(c, dict) else getattr(c, "id", "unknown") for c in ranked_chunks]

        # 9. Persist to Database
        db_uuid = str(uuid.uuid4())
        
        # Serialize the final fully-translated payload to store in `ai_response_raw`
        final_serialized_response = json.dumps(structured_data)

        symptom_check = SymptomCheck(
            uuid=db_uuid,
            user_id=user_id,
            input_text=request.text,
            input_language=input_lang,
            translated_text=translated_text if input_lang != "en" else None,
            ai_response_raw=final_serialized_response,
            symptoms_extracted=structured_data.get("symptoms_identified", []),
            differential_diagnoses=structured_data.get("differential_diagnoses", []),
            urgency_level=structured_data.get("urgency", "medium"),
            advice=structured_data.get("advice", ""),
            rag_chunks_used=chunk_ids,
            model_used=model_used,
            latency_ms=latency_ms
        )

        db.add(symptom_check)
        await db.commit()
        await db.refresh(symptom_check)

        logger.info("symptom_v2_check_persisted", check_id=symptom_check.id, uuid=db_uuid, latency_ms=latency_ms)

        return SymptomCheckerAnalyzeResponse(
            check_id=symptom_check.uuid,
            text=symptom_check.input_text,
            created_at=symptom_check.created_at,
            urgency=symptom_check.urgency_level,
            urgency_reason=structured_data.get("urgency_reason"),
            symptoms_identified=[
                SymptomCheckerIdentified(
                    name=s.get("name", "Unknown"),
                    icd10=s.get("icd10", "R50.9")
                ) for s in structured_data.get("symptoms_identified", [])
            ],
            differential_diagnoses=[
                SymptomCheckerDifferential(
                    condition=d.get("condition", "Unknown"),
                    probability=d.get("probability", "moderate"),
                    icd10=d.get("icd10", "B34.9")
                ) for d in structured_data.get("differential_diagnoses", [])
            ],
            advice=symptom_check.advice,
            when_to_seek_care=structured_data.get("when_to_seek_care", "Consult your physician."),
            disclaimer=structured_data.get("disclaimer", "This is not a medical diagnosis. Consult a qualified physician."),
            response_language=target_lang
        )

    @staticmethod
    async def get_symptom_history(
        db: AsyncSession,
        user_id: int,
        page: int = 1,
        page_size: int = 20
    ) -> SymptomHistoryResponse:
        """Retrieves a paginated list of past symptom checks for a user."""
        # Calculate offset
        offset = (page - 1) * page_size
        
        # Query total count
        from sqlalchemy import func
        count_query = select(func.count(SymptomCheck.id)).where(SymptomCheck.user_id == user_id)
        count_result = await db.execute(count_query)
        total = count_result.scalar_one()

        # Query paginated records
        query = (
            select(SymptomCheck)
            .where(SymptomCheck.user_id == user_id)
            .order_by(SymptomCheck.created_at.desc())
            .offset(offset)
            .limit(page_size)
        )
        result = await db.execute(query)
        records = result.scalars().all()

        items = [_map_to_new_response(r) for r in records]
        total_pages = (total + page_size - 1) // page_size if page_size > 0 else 0
        has_next_page = page < total_pages
        
        return SymptomHistoryResponse(
            items=items,
            total=total,
            page=page,
            page_size=page_size,
            pageSize=page_size,
            has_next_page=has_next_page,
            hasNextPage=has_next_page
        )

    @staticmethod
    async def get_symptom_by_uuid(
        db: AsyncSession,
        user_id: int,
        uuid: str
    ) -> SymptomCheckerAnalyzeResponse:
        """Retrieves a specific symptom check by UUID or ID, ensuring owner authentication."""
        is_int = False
        try:
            int_id = int(uuid)
            is_int = True
        except ValueError:
            pass

        if is_int:
            query = select(SymptomCheck).where(
                SymptomCheck.id == int_id,
                SymptomCheck.user_id == user_id
            )
        else:
            query = select(SymptomCheck).where(
                SymptomCheck.uuid == uuid,
                SymptomCheck.user_id == user_id
            )
        result = await db.execute(query)
        record = result.scalar_one_or_none()

        if not record:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Symptom check record not found"
            )

        return _map_to_new_response(record)

    @staticmethod
    async def delete_symptom_check(
        db: AsyncSession,
        user_id: int,
        check_id: str
    ) -> None:
        """Physically deletes a symptom check record ensuring owner authentication."""
        is_int = False
        try:
            int_id = int(check_id)
            is_int = True
        except ValueError:
            pass

        if is_int:
            query = select(SymptomCheck).where(
                SymptomCheck.id == int_id,
                SymptomCheck.user_id == user_id
            )
        else:
            query = select(SymptomCheck).where(
                SymptomCheck.uuid == check_id,
                SymptomCheck.user_id == user_id
            )
        result = await db.execute(query)
        record = result.scalar_one_or_none()

        if not record:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Symptom check record not found or already deleted"
            )

        await db.delete(record)
        await db.commit()
