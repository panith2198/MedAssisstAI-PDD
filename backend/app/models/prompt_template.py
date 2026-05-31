from sqlalchemy import Column, BigInteger, String, Text, Boolean
from app.db.base import Base, TimestampMixin

class PromptTemplate(Base, TimestampMixin):
    __tablename__ = "prompt_templates"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    mode = Column(String(50), nullable=False, unique=True, index=True)  # 'book' or 'general'
    template_text = Column(Text, nullable=False)
    version = Column(String(20), nullable=False, default="1.0.0")
    is_active = Column(Boolean, default=True, nullable=False)
