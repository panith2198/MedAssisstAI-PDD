import uuid
from sqlalchemy import Column, BigInteger, String, Boolean, Enum, ForeignKey, Integer, Index, JSON, Text
from sqlalchemy.dialects.mysql import CHAR, LONGTEXT
from sqlalchemy.orm import relationship
from app.db.base import Base, TimestampMixin

class Conversation(Base, TimestampMixin):
    __tablename__ = "conversations"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)

    user = relationship("User", back_populates="conversations")
    title = Column(String(255), nullable=True)
    context_type = Column(Enum('symptom', 'lab', 'general', name='context_type_enum'), default='general', nullable=False)
    reference_id = Column(BigInteger, nullable=True)
    message_count = Column(Integer, default=0, nullable=False)
    is_archived = Column(Boolean, default=False, nullable=False)

    # Relationships
    messages = relationship("Message", back_populates="conversation", cascade="all, delete-orphan")

    __table_args__ = (
        Index('idx_conversations_reference', 'context_type', 'reference_id'),
    )


class Message(Base, TimestampMixin):
    __tablename__ = "messages"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False, default=lambda: str(uuid.uuid4()))
    conversation_id = Column(BigInteger, ForeignKey("conversations.id", ondelete="CASCADE"), nullable=False)
    role = Column(Enum('user', 'assistant', 'system', name='message_role_enum'), nullable=False)
    content = Column(Text().with_variant(LONGTEXT, "mysql"), nullable=False)
    language = Column(String(10), default='en', nullable=False)
    rag_chunks_used = Column(JSON, nullable=True)
    token_count = Column(Integer, nullable=True)

    # Relationships
    conversation = relationship("Conversation", back_populates="messages")
