from fastapi import APIRouter, Depends, Header, Request
from fastapi.responses import StreamingResponse
from sqlalchemy.ext.asyncio import AsyncSession
from app.dependencies import get_current_user, get_db
from app.schemas.chat import (
    ChatMessageRequest, ChatMessageResponse,
    ConversationCreateRequest, ConversationCreateResponse,
    ChatMessageRequestV2, ChatMessageResponseV2,
    ConversationMessageHistoryResponse, ConversationListResponse
)
from app.models.user import User
from app.services.chat_service import ChatService
from app.services.audit_service import AuditService

router = APIRouter()

# Keep old route for backward compatibility
@router.post("/message", response_model=ChatMessageResponse)
async def send_message(
    request: ChatMessageRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Send a message in a medical conversation, triggering RAG & AI consultation."""
    res = await ChatService.respond_to_message(db, current_user.id, request)
    await AuditService.log_action(
        db,
        "legacy_chat_message",
        current_user.id,
        "User sent legacy chat message"
    )
    return res

@router.post("/conversations", response_model=ConversationCreateResponse)
async def create_conversation(
    payload: ConversationCreateRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Create a new conversation session, optionally linked to a symptom check or lab report."""
    res = await ChatService.create_conversation(db, current_user.id, payload)
    await AuditService.log_action(
        db,
        "create_conversation",
        current_user.id,
        f"User created new conversation thread (uuid={res.conversation_id}, type={payload.context_type})"
    )
    return res

@router.get("/conversations", response_model=ConversationListResponse)
async def list_conversations(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Retrieve all conversations for the authenticated user."""
    res = await ChatService.get_conversations(db, current_user.id)
    return res

@router.post("/conversations/{conv_id}/messages")
async def send_conversation_message(
    conv_id: str,
    payload: ChatMessageRequestV2,
    request: Request,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Send a message and get an AI response. Supports SSE streaming via Accept: text/event-stream header."""
    accept_header = request.headers.get("accept", "")
    if "text/event-stream" in accept_header:
        generator = ChatService.respond_to_message_stream(db, current_user.id, conv_id, payload)
        await AuditService.log_action(
            db,
            "send_chat_message_stream",
            current_user.id,
            f"User sent message in stream mode for conversation UUID: {conv_id}"
        )
        return StreamingResponse(generator, media_type="text/event-stream")
    else:
        res = await ChatService.respond_to_message_v2(db, current_user.id, conv_id, payload)
        await AuditService.log_action(
            db,
            "send_chat_message_v2",
            current_user.id,
            f"User sent message in standard mode for conversation UUID: {conv_id}"
        )
        return res

@router.get("/conversations/{conv_id}/messages", response_model=ConversationMessageHistoryResponse)
async def get_conversation_history(
    conv_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Retrieve full message history for a conversation."""
    res = await ChatService.get_conversation_messages(db, current_user.id, conv_id)
    await AuditService.log_action(
        db,
        "read_chat_history",
        current_user.id,
        f"User retrieved message history for conversation UUID: {conv_id}"
    )
    return res

@router.delete("/conversations/{conv_id}", status_code=200)
async def delete_conversation(
    conv_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Delete a conversation session and all its messages."""
    await ChatService.delete_conversation(db, current_user.id, conv_id)
    await AuditService.log_action(
        db,
        "delete_conversation",
        current_user.id,
        f"User deleted conversation UUID: {conv_id}"
    )
    return {"message": "Conversation deleted"}

@router.delete("/conversations/{conv_id}/messages", status_code=200)
async def clear_conversation_history(
    conv_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Clear all messages inside a conversation session."""
    await ChatService.clear_conversation_messages(db, current_user.id, conv_id)
    await AuditService.log_action(
        db,
        "clear_chat_history",
        current_user.id,
        f"User cleared message history for conversation UUID: {conv_id}"
    )
    return {"message": "Message history cleared"}

