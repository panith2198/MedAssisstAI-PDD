from sqlalchemy import Column, BigInteger, String, Text
from app.db.base import Base, TimestampMixin

class AuditLog(Base, TimestampMixin):
    __tablename__ = "audit_logs"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    action = Column(String(255), nullable=False)
    user_id = Column(BigInteger, nullable=True)
    details = Column(Text, nullable=True)
