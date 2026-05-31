from typing import Optional
from sqlalchemy.ext.asyncio import AsyncSession
from app.models.audit import AuditLog
from app.utils.logger import logger

class AuditService:
    @staticmethod
    async def log_action(db: AsyncSession, action: str, user_id: Optional[int], details: str):
        """
        Write a HIPAA-compliant audit log entry for PHI access or modification.
        """
        try:
            log_entry = AuditLog(
                action=action,
                user_id=user_id,
                details=details
            )
            db.add(log_entry)
            await db.commit()
            logger.info("audit_log_written", action=action, user_id=user_id)
        except Exception as e:
            logger.error("audit_log_write_failed", action=action, user_id=user_id, error=str(e))
