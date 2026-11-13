from pydantic import BaseModel, Field
from datetime import datetime
from typing import Optional, List, Any, Dict
from enum import Enum

class ContextTypeEnum(str, Enum):
    symptom = "symptom"
    lab = "lab"
    general = "general"

class MessageRoleEnum(str, Enum):
    user = "user"
    assistant = "assistant"
    system = "system"

# --- Message Schemas ---

class MessageResponse(BaseModel):
    id: int
    conversation_id: int
    role: MessageRoleEnum
    content: str
    language: str
    rag_chunks_used: Optional[List[str]] = None
    token_count: Optional[int] = None
    created_at: datetime
    updated_at: datetime

    class Config:
        from_attributes = True

# --- Conversation Schemas ---

class ConversationCreate(BaseModel):
    title: Optional[str] = Field(None, max_length=255)
    context_type: ContextTypeEnum = ContextTypeEnum.general
    reference_id: Optional[int] = None

class ConversationUpdate(BaseModel):
    title: Optional[str] = Field(None, max_length=255)
    is_archived: Optional[bool] = None

class ConversationResponse(BaseModel):
    id: int
    uuid: str
    user_id: int
    title: Optional[str] = None
    context_type: ContextTypeEnum
    reference_id: Optional[int] = None
    message_count: int
    is_archived: bool
    created_at: datetime
    updated_at: datetime
    messages: List[MessageResponse] = []

    class Config:
        from_attributes = True

# --- Chat API Request / Response Schemas ---

class ChatMessageRequest(BaseModel):
    conversation_id: Optional[int] = None
    message: str = Field(..., min_length=1, description="Message content from user")

class ChatMessageResponse(BaseModel):
    conversation_id: int
    reply: str
    language: str
    rag_chunks_used: Optional[List[str]] = Field(default_factory=list, description="List of chunk IDs used for grounding")
    token_count: Optional[int] = None


# --- New Chat / Conversational AI Schemas matching Specifications ---

class ConversationCreateRequest(BaseModel):
    context_type: ContextTypeEnum
    reference_id: Optional[str] = None  # UUID of symptom check or lab report
    title: Optional[str] = Field(None, max_length=255)

class ConversationCreateResponse(BaseModel):
    conversation_id: str
    created_at: datetime

class ChatMessageRequestV2(BaseModel):
    content: str = Field(..., min_length=1)
    language: Optional[str] = "en"

class ChatMessageSource(BaseModel):
    title: str
    chunk_id: str

class ChatMessageResponseV2(BaseModel):
    message_id: str
    role: str
    content: str
    sources: List[ChatMessageSource] = []

class ConversationMessageItem(BaseModel):
    message_id: str
    role: str
    content: str
    language: str
    created_at: datetime
    sources: List[ChatMessageSource] = []

class ConversationMessageHistoryResponse(BaseModel):
    messages: List[ConversationMessageItem]
    total: int


class ConversationListItem(BaseModel):
    conversation_id: str
    title: Optional[str] = None
    context_type: str
    reference_id: Optional[int] = None
    message_count: int = 0
    created_at: datetime
    updated_at: datetime


class ConversationListResponse(BaseModel):
    conversations: List[ConversationListItem]
