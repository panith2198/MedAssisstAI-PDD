import sys
import asyncio
from app.core.celery_app import celery_app
from app.db.session import AsyncSessionLocal
from app.services.lab_report_service import LabReportService
from app.utils.logger import logger

# Set selector event loop policy on Windows to avoid 'NoneType' object has no attribute 'send'/closed loop issues
if sys.platform == "win32":
    asyncio.set_event_loop_policy(asyncio.WindowsSelectorEventLoopPolicy())

@celery_app.task(name="app.tasks.lab_report.process_lab_report_task")
def process_lab_report_task(report_uuid: str, user_id: int):
    """
    Background worker task to extract biomarkers and interpret a lab report document.
    """
    logger.info("celery_lab_report_task_started", report_uuid=report_uuid, user_id=user_id)
    
    async def _run_wrapper():
        try:
            async with AsyncSessionLocal() as db:
                await LabReportService.async_analyze_report(db, report_uuid, user_id)
            logger.info("celery_lab_report_task_completed_successfully", report_uuid=report_uuid, user_id=user_id)
        except Exception as e:
            logger.error("celery_lab_report_task_failed", report_uuid=report_uuid, user_id=user_id, error=str(e))
            try:
                async with AsyncSessionLocal() as db:
                    from sqlalchemy.future import select
                    from app.models.lab_report import LabReport
                    query = select(LabReport).where(LabReport.uuid == report_uuid)
                    res = await db.execute(query)
                    report = res.scalar_one_or_none()
                    if report:
                        report.status = "failed"
                        report.summary = f"Processing error: {str(e)}"
                        await db.commit()
            except Exception as db_err:
                logger.error("celery_failed_to_mark_report_failed_in_db", report_uuid=report_uuid, error=str(db_err))
            raise e
        finally:
            from app.db.session import engine
            await engine.dispose()

    try:
        asyncio.run(_run_wrapper())
    except Exception as e:
        raise e
