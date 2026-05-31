from fastapi import APIRouter, Depends, status
from sqlalchemy.ext.asyncio import AsyncSession
from app.dependencies import get_current_user, get_db
from app.schemas.user import (
    UserResponse, UserUpdate, UserUpdateResponse,
    UserHealthProfileUpdate, HealthProfileUpdateResponse
)
from app.models.user import User
from app.services.user_service import UserService
from app.services.audit_service import AuditService

router = APIRouter()

@router.get("/me", response_model=UserResponse, status_code=status.HTTP_200_OK)
async def get_me(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Get profile of the currently authenticated user."""
    await AuditService.log_action(
        db, 
        "read_user_profile", 
        current_user.id, 
        f"User read health profile of user UUID: {current_user.uuid}"
    )
    return current_user

@router.put("/me", response_model=UserUpdateResponse, status_code=status.HTTP_200_OK)
async def update_profile(
    payload: UserUpdate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Update general profile fields of the currently authenticated user."""
    updated_user = await UserService.update_user(db, current_user, payload)
    await AuditService.log_action(
        db, 
        "update_user_profile", 
        current_user.id, 
        f"User updated general profile: {payload.model_dump(exclude_unset=True)}"
    )
    return UserUpdateResponse(uuid=updated_user.uuid, updated_at=updated_user.updated_at)

@router.put("/me/health-profile", response_model=HealthProfileUpdateResponse, status_code=status.HTTP_200_OK)
async def update_health_profile(
    payload: UserHealthProfileUpdate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    """Create or update the clinical health profile for the currently authenticated user."""
    await UserService.update_health_profile(db, current_user, payload)
    await AuditService.log_action(
        db, 
        "update_health_profile", 
        current_user.id, 
        f"User updated health profile markers"
    )
    return HealthProfileUpdateResponse(message="Health profile updated")
