from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from sqlalchemy.orm import selectinload
from app.models.user import User, UserHealthProfile
from app.schemas.user import UserUpdate, UserHealthProfileUpdate

class UserService:
    @staticmethod
    async def get_by_id(db: AsyncSession, user_id: str) -> User:
        """Fetches user by ID, eagerly loading their clinical health profile."""
        query = select(User).options(selectinload(User.health_profile)).where(User.id == int(user_id))
        result = await db.execute(query)
        return result.scalar_one_or_none()

    @staticmethod
    async def update_user(db: AsyncSession, user: User, data: UserUpdate) -> User:
        """Updates basic user profile properties dynamically."""
        update_data = data.model_dump(exclude_unset=True)
        for field, value in update_data.items():
            if field == "gender" and value is not None:
                setattr(user, field, value.value)
            else:
                setattr(user, field, value)
        await db.commit()
        await db.refresh(user)
        return user

    @staticmethod
    async def update_health_profile(db: AsyncSession, user: User, data: UserHealthProfileUpdate) -> UserHealthProfile:
        """Creates or updates the clinical health profile associated with a user."""
        profile = user.health_profile
        if not profile:
            # Fallback db check
            query = select(UserHealthProfile).where(UserHealthProfile.user_id == user.id)
            result = await db.execute(query)
            profile = result.scalar_one_or_none()
            if profile:
                user.health_profile = profile

        if not profile:
            profile = UserHealthProfile(
                user_id=user.id,
                height_cm=None,
                weight_kg=None,
                blood_group=None,
                allergies=[],
                chronic_conditions=[],
                current_medications=[],
                family_history={}
            )
            db.add(profile)
            await db.flush()
            user.health_profile = profile

        update_data = data.model_dump(exclude_unset=True)
        for field, value in update_data.items():
            if value == "":
                value = None
            setattr(profile, field, value)

        await db.commit()
        await db.refresh(profile)
        try:
            await db.refresh(user)
        except Exception:
            pass
        return profile
