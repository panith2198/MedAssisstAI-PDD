from sqlalchemy import Column, BigInteger, String, Text, Enum, JSON, ForeignKey, Integer
from sqlalchemy.dialects.mysql import CHAR, LONGTEXT
from sqlalchemy.orm import relationship
from app.db.base import Base, TimestampMixin

class SymptomCheck(Base, TimestampMixin):
    __tablename__ = "symptom_checks"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)

    user = relationship("User", back_populates="symptom_checks")
    input_text = Column(Text, nullable=False)
    input_language = Column(String(10), nullable=False)
    translated_text = Column(Text, nullable=True)
    ai_response_raw = Column(Text().with_variant(LONGTEXT, "mysql"), nullable=False)
    symptoms_extracted = Column(JSON, nullable=False)
    differential_diagnoses = Column(JSON, nullable=False)
    urgency_level = Column(Enum('low', 'medium', 'high', 'emergency', name='urgency_enum'), nullable=False)
    advice = Column(Text, nullable=False)
    rag_chunks_used = Column(JSON, nullable=True)
    model_used = Column(String(50), nullable=False)
    latency_ms = Column(Integer, nullable=True)
