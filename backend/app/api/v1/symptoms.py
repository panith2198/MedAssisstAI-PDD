from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.ext.asyncio import AsyncSession
from app.dependencies import get_current_user, get_db
from app.schemas.symptom import (
    SymptomAnalyzeRequest, SymptomAnalyzeResponse,
    SymptomCheckerAnalyzeRequest, SymptomCheckerAnalyzeResponse,
    SymptomHistoryResponse
)
from app.models.user import User
from app.services.symptom_service import SymptomService
from app.services.audit_service import AuditService

router = APIRouter()

# --- Old API Endpoints (backward compatibility) ---

@router.post("/check", response_model=SymptomAnalyzeResponse, status_code=status.HTTP_200_OK)
async def check_symptoms(
    request: SymptomAnalyzeRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Analyze symptoms and provide preliminary insights and guidelines."""
    res = await SymptomService.analyze_symptoms(db, current_user.id, request)
    await AuditService.log_action(
        db,
        "legacy_check_symptoms",
        current_user.id,
        "User ran legacy symptom check"
    )
    return res


# --- New API Endpoints matching Specifications ---

@router.post("/analyze", response_model=SymptomCheckerAnalyzeResponse, status_code=status.HTTP_200_OK)
async def analyze_symptoms(
    request: SymptomCheckerAnalyzeRequest,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Core endpoint: analyze user-described symptoms using RAG + AI and return structured ICD-10 data."""
    res = await SymptomService.analyze_symptoms_v2(db, current_user.id, request)
    await AuditService.log_action(
        db,
        "analyze_symptoms",
        current_user.id,
        f"User triggered AI symptom checker analysis (language={request.language})"
    )
    return res

@router.get("/history", response_model=SymptomHistoryResponse, status_code=status.HTTP_200_OK)
async def get_symptom_history(
    page: int = Query(1, ge=1, description="Page number"),
    page_size: int = Query(20, ge=1, le=100, description="Items per page"),
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Retrieve a paginated list of past symptom checks for the current authenticated user."""
    res = await SymptomService.get_symptom_history(db, current_user.id, page, page_size)
    await AuditService.log_action(
        db,
        "read_symptom_history",
        current_user.id,
        f"User retrieved symptom history (page={page}, page_size={page_size})"
    )
    return res

@router.get("/{check_id}", response_model=SymptomCheckerAnalyzeResponse, status_code=status.HTTP_200_OK)
async def get_symptom_by_id(
    check_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Retrieve a specific symptom check by its UUID."""
    res = await SymptomService.get_symptom_by_uuid(db, current_user.id, check_id)
    await AuditService.log_action(
        db,
        "read_symptom_detail",
        current_user.id,
        f"User retrieved symptom check details for UUID: {check_id}"
    )
    return res

@router.delete("/{check_id}", status_code=status.HTTP_200_OK)
async def delete_symptom_check(
    check_id: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Delete a symptom check record by its UUID or ID."""
    await SymptomService.delete_symptom_check(db, current_user.id, check_id)
    await AuditService.log_action(
        db,
        "delete_symptom_check",
        current_user.id,
        f"User deleted symptom check UUID/ID: {check_id}"
    )
    return {"message": "Symptom check deleted"}

