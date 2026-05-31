from sqlalchemy import Column, BigInteger, String, Integer, DateTime
from sqlalchemy.dialects.mysql import CHAR
from app.db.base import Base, TimestampMixin

class KnowledgeDocument(Base, TimestampMixin):
    __tablename__ = "knowledge_documents"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    title = Column(String(500), nullable=False)
    source = Column(String(500), nullable=False)
    category = Column(String(100), nullable=False)
    language = Column(String(10), default='en', nullable=False)
    chunk_count = Column(Integer, default=0, nullable=False)
    indexed_at = Column(DateTime, nullable=True)
    checksum = Column(CHAR(64), unique=True, index=True, nullable=False)
