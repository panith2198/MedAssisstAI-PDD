from fastapi import APIRouter, Depends
from app.dependencies import get_current_user
from app.models.user import User

router = APIRouter()

@router.get("/stats")
async def get_system_stats(current_user: User = Depends(get_current_user)):
    """Fetch administrative analytics and health details."""
    if current_user.role != "admin":
        return {"error": "Unauthorized"}
    return {"users_count": 0, "active_sessions": 0}
