from fastapi import APIRouter, Depends, UploadFile, File, Form, Query, status, BackgroundTasks, Response
from sqlalchemy.ext.asyncio import AsyncSession
from datetime import date
from typing import Optional

from app.dependencies import get_current_user, get_db
from app.schemas.lab_report import (
    LabReportResponse, LabReportUploadResponse, LabReportStatusResponse, LabReportListResponse
)
from app.models.user import User
from app.services.lab_report_service import LabReportService
from app.tasks.lab_report import process_lab_report_task
from app.services.audit_service import AuditService
from app.utils.logger import logger

router = APIRouter()

# --- Old API Endpoints (backward compatibility) ---

@router.post("/process-sync", response_model=LabReportResponse, status_code=status.HTTP_200_OK)
async def upload_lab_report_sync(
    file: UploadFile = File(...),
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Legacy synchronous endpoint: upload and parse a lab report (PDF/Image) blockingly."""
    res = await LabReportService.process_report(db, current_user.id, file)
    await AuditService.log_action(
        db,
        "legacy_process_lab_report",
        current_user.id,
        f"User synchronously processed lab report file: {file.filename}"
    )
    return res


async def run_analysis_in_background(report_uuid: str, user_id: int):
    logger.info("fastapi_background_task_started", report_uuid=report_uuid, user_id=user_id)
    try:
        from app.db.session import AsyncSessionLocal
        async with AsyncSessionLocal() as db:
            await LabReportService.async_analyze_report(db, report_uuid, user_id)
        logger.info("fastapi_background_task_completed", report_uuid=report_uuid, user_id=user_id)
    except Exception as e:
        logger.error("fastapi_background_task_failed", report_uuid=report_uuid, user_id=user_id, error=str(e))
        try:
            from app.db.session import AsyncSessionLocal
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
            logger.error("fastapi_failed_to_mark_report_failed_in_db", report_uuid=report_uuid, error=str(db_err))

# --- New API Endpoints matching Specifications ---

@router.post("/upload", response_model=LabReportUploadResponse, status_code=status.HTTP_200_OK)
async def upload_lab_report(
    background_tasks: BackgroundTasks,
    file: UploadFile = File(...),
    report_date: Optional[date] = Form(None, description="Date the report was issued"),
    notes: Optional[str] = Form(None, description="Optional user notes or description"),
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """
    Upload a lab report PDF or image. Triggers async analysis pipeline via Celery (or falls back to FastAPI BackgroundTasks if Celery is offline).
    """
    report = await LabReportService.create_pending_report(db, current_user.id, file, report_date, notes)
    
    # Check if Celery is active
    celery_active = False
    try:
        from app.core.celery_app import celery_app
        inspect = celery_app.control.inspect()
        stats = inspect.stats()
        celery_active = stats is not None and len(stats) > 0
    except Exception:
        pass

    if celery_active:
        # Trigger async analysis via Celery
        process_lab_report_task.delay(report.uuid, current_user.id)
        logger.info("dispatched_to_celery", report_uuid=report.uuid)
    else:
        # Fallback to FastAPI BackgroundTasks directly
        background_tasks.add_task(run_analysis_in_background, report.uuid, current_user.id)
        logger.info("dispatched_to_fastapi_background_tasks", report_uuid=report.uuid)
    
    await AuditService.log_action(
        db,
        "upload_lab_report",
        current_user.id,
        f"User uploaded lab report file: {file.filename} (uuid={report.uuid})"
    )
    
    poll_url = f"/api/v1/lab-reports/{report.uuid}/status"
    return LabReportUploadResponse(
        report_id=report.uuid,
        status="processing",
        message="Report uploaded. Analysis will complete in ~30 seconds.",
        poll_url=poll_url
    )

@router.get("/{report_id}/status", response_model=LabReportStatusResponse, status_code=status.HTTP_200_OK)
async def get_lab_report_status(
    report_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """
    Poll processing status. Returns full analysis when status=done.
    """
    res = await LabReportService.get_report_status(db, current_user.id, report_id)
    await AuditService.log_action(
        db,
        "read_lab_report_status",
        current_user.id,
        f"User queried lab report status for UUID: {report_id}"
    )
    return res

@router.get("", response_model=LabReportListResponse, status_code=status.HTTP_200_OK)
async def list_lab_reports(
    page: int = Query(1, ge=1, description="Page number"),
    page_size: int = Query(20, ge=1, le=100, description="Items per page"),
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """
    List all active lab reports for the authenticated user.
    """
    res = await LabReportService.list_reports(db, current_user.id, page, page_size)
    await AuditService.log_action(
        db,
        "read_lab_reports_list",
        current_user.id,
        f"User listed lab reports (page={page}, page_size={page_size})"
    )
    return res

@router.get("/{report_id}/file", status_code=status.HTTP_200_OK)
async def get_lab_report_file(
    report_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """
    Retrieve and decrypt the uploaded lab report file for preview.
    """
    file_content, file_name, file_type = await LabReportService.get_report_file(db, current_user.id, report_id)
    
    media_type = "application/pdf"
    if file_type == "png":
        media_type = "image/png"
    elif file_type in ("jpeg", "jpg"):
        media_type = "image/jpeg"
        
    return Response(
        content=file_content,
        media_type=media_type,
        headers={
            "Content-Disposition": f'inline; filename="{file_name}"'
        }
    )

@router.delete("/{report_id}", status_code=status.HTTP_200_OK)
async def delete_lab_report(
    report_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """
    Soft-delete a lab report and its associated file.
    """
    await LabReportService.soft_delete_report(db, current_user.id, report_id)
    await AuditService.log_action(
        db,
        "delete_lab_report",
        current_user.id,
        f"User soft-deleted lab report UUID: {report_id}"
    )
    return {"message": "Report deleted"}
