import uuid
import random
from datetime import datetime, timezone
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from fastapi import HTTPException, status
from app.models.user import User, UserHealthProfile, UserRefreshToken
from app.schemas.auth import (
    UserRegister, UserRegisterResponse, UserRegData,
    UserLoginResponse, TokenRefreshResponse
)
from app.core.security import (
    get_password_hash, verify_password, create_access_token,
    create_refresh_token, decode_access_token
)
from app.utils.cache import cache
from app.utils.logger import logger
from app.config import settings
from app.services.notification_service import NotificationService

class AuthService:
    @staticmethod
    async def register_user(db: AsyncSession, data: UserRegister) -> UserRegisterResponse:
        """
        Registers a new user inside a transaction, automatically creating their
        unique public UUID and default linked clinical health profile.
        Enforces password minimum length of 8 characters.
        Saves the generated refresh token in the DB.
        """
        # Enforce minimum 8 characters password
        if len(data.password) < 8:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Password must be at least 8 characters long"
            )

        # Check if email is already registered
        query = select(User).where(User.email == data.email)
        result = await db.execute(query)
        if result.scalar_one_or_none():
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST, 
                detail="Email already registered"
            )

        # Generate fresh public UUID and secure password hash
        new_uuid = str(uuid.uuid4())
        hashed_pwd = get_password_hash(data.password)

        new_user = User(
            uuid=new_uuid,
            email=data.email,
            hashed_password=hashed_pwd,
            full_name=data.full_name,
            phone=data.phone,
            date_of_birth=data.date_of_birth,
            gender=data.gender.value if data.gender else 'U',
            preferred_lang=data.preferred_lang,
            is_verified=False,
            role="user"
        )
        db.add(new_user)
        await db.flush()  # Extract user ID for health profile linkage

        # Create linked health profile record
        health_profile = UserHealthProfile(
            user_id=new_user.id,
            height_cm=None,
            weight_kg=None,
            blood_group=None,
            allergies=[],
            chronic_conditions=[],
            current_medications=[],
            family_history={}
        )
        db.add(health_profile)

        # Generate JWT tokens
        access_token = create_access_token(
            user_id=new_user.id,
            uuid_str=new_uuid,
            role=new_user.role,
            email=new_user.email
        )
        refresh_token = create_refresh_token(new_user.id)

        # Save refresh token in DB
        rt_payload = decode_access_token(refresh_token)
        db_rt = UserRefreshToken(
            user_id=new_user.id,
            token=refresh_token,
            jti=rt_payload.jti,
            expires_at=rt_payload.exp
        )
        db.add(db_rt)

        await db.commit()
        await db.refresh(new_user)

        logger.info("new_user_registered_successfully", user_id=new_user.id, uuid=new_uuid)

        # Generate 6-digit email verification OTP and save to Redis (expires in 15 minutes)
        otp_code = f"{random.randint(100000, 999999)}"
        otp_key = f"verify_email:{otp_code}"
        await cache.set(otp_key, str(new_user.id), expire=900)  # 15 minutes
        logger.info("email_verification_otp_generated", email=new_user.email, otp=otp_code)

        # Send verification email via NotificationService
        try:
            await NotificationService.send_verification_otp(new_user.email, otp_code)
        except Exception as e:
            logger.error("register_email_otp_failed_sending", email=new_user.email, error=str(e))

        expires_in = settings.ACCESS_TOKEN_EXPIRE_MINUTES * 60

        return UserRegisterResponse(
            user=UserRegData(uuid=new_uuid, email=new_user.email),
            access_token=access_token,
            refresh_token=refresh_token,
            token_type="Bearer",
            expires_in=expires_in
        )

    @staticmethod
    async def login_user(db: AsyncSession, email: str, password: str) -> UserLoginResponse:
        """Validates credentials, saves refresh token in DB, and returns access + refresh tokens."""
        query = select(User).where(User.email == email)
        result = await db.execute(query)
        user = result.scalar_one_or_none()
        
        if not user or not verify_password(password, user.hashed_password):
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED, 
                detail="Invalid email or password"
            )
            
        if not user.is_active:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="User account is inactive"
            )

        if not user.is_verified:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Email not verified. Please verify your email first."
            )

        access_token = create_access_token(
            user_id=user.id,
            uuid_str=user.uuid,
            role=user.role,
            email=user.email
        )
        refresh_token = create_refresh_token(user.id)

        # Save refresh token in DB
        rt_payload = decode_access_token(refresh_token)
        db_rt = UserRefreshToken(
            user_id=user.id,
            token=refresh_token,
            jti=rt_payload.jti,
            expires_at=rt_payload.exp
        )
        db.add(db_rt)
        await db.commit()

        expires_in = settings.ACCESS_TOKEN_EXPIRE_MINUTES * 60

        logger.info("user_logged_in_successfully", user_id=user.id)
        return UserLoginResponse(
            access_token=access_token,
            refresh_token=refresh_token,
            token_type="Bearer",
            expires_in=expires_in
        )

    @staticmethod
    async def refresh_tokens(db: AsyncSession, refresh_token: str) -> tuple[str, str, int]:
        """
        Exchanges a valid refresh token for a new access token.
        Rotates the refresh token by revoking the old one and generating a new one.
        """
        try:
            payload = decode_access_token(refresh_token)
        except Exception:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid refresh token"
            )

        if payload.type != "refresh":
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid token type"
            )

        # Check if the refresh token JTI has been blacklisted in Redis
        is_revoked = await cache.is_blacklisted(payload.jti)
        if is_revoked:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Refresh token has been revoked"
            )

        # Retrieve and validate refresh token from DB
        rt_query = select(UserRefreshToken).where(
            UserRefreshToken.token == refresh_token,
            UserRefreshToken.is_revoked == False
        )
        rt_res = await db.execute(rt_query)
        db_rt = rt_res.scalar_one_or_none()
        
        if not db_rt:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Refresh token has been revoked or is invalid"
            )

        now = datetime.now(timezone.utc)
        if db_rt.expires_at.replace(tzinfo=timezone.utc) < now:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Refresh token has expired"
            )

        # Load active user
        try:
            user_id = int(payload.sub)
            query = select(User).where(User.id == user_id)
            result = await db.execute(query)
            user = result.scalar_one_or_none()
        except (ValueError, TypeError):
            user = None

        if not user or not user.is_active:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="User account is inactive or not found"
            )

        # Rotate: Revoke old refresh token in DB & blacklist in Redis
        db_rt.is_revoked = True
        db.add(db_rt)
        
        time_left = int((db_rt.expires_at.replace(tzinfo=timezone.utc) - now).total_seconds())
        if time_left > 0:
            await cache.blacklist_token(db_rt.jti, time_left)

        # Generate fresh tokens
        new_access_token = create_access_token(
            user_id=user.id,
            uuid_str=user.uuid,
            role=user.role,
            email=user.email
        )
        new_refresh_token = create_refresh_token(user.id)
        
        # Save new refresh token to DB
        rt_payload = decode_access_token(new_refresh_token)
        new_db_rt = UserRefreshToken(
            user_id=user.id,
            token=new_refresh_token,
            jti=rt_payload.jti,
            expires_at=rt_payload.exp
        )
        db.add(new_db_rt)
        await db.commit()

        expires_in = settings.ACCESS_TOKEN_EXPIRE_MINUTES * 60

        logger.info("token_refreshed_and_rotated_successfully", user_id=user.id)
        return new_access_token, new_refresh_token, expires_in

    @staticmethod
    async def logout_user(db: AsyncSession, token: str) -> bool:
        """
        Revokes a JWT token by extracting its unique identifier (jti)
        and caching it in the Redis blacklist for its remaining lifespan.
        Also revokes all database refresh tokens associated with the user.
        """
        try:
            payload = decode_access_token(token)
            now = datetime.now(timezone.utc)
            # Calculate remaining seconds until the token naturally expires
            time_left = int((payload.exp - now).total_seconds())
            
            if time_left > 0:
                await cache.blacklist_token(payload.jti, time_left)
                
            # Revoke refresh tokens in DB
            user_id = int(payload.sub)
            from sqlalchemy import update
            
            stmt = update(UserRefreshToken).where(
                UserRefreshToken.user_id == user_id,
                UserRefreshToken.is_revoked == False
            ).values(is_revoked=True)
            await db.execute(stmt)
            await db.commit()
            
            logger.info("jwt_token_blacklisted_and_refresh_tokens_revoked", jti=payload.jti, user_id=user_id)
            return True
        except Exception as e:
            logger.error("jwt_token_revocation_failed", error=str(e))
            
        return False

    @staticmethod
    async def verify_email(db: AsyncSession, token: str) -> bool:
        """Verifies a user's email using a 6-digit OTP code stored in Redis."""
        otp_key = f"verify_email:{token}"
        user_id_str = await cache.get(otp_key)
        
        if not user_id_str:
            return False

        try:
            user_id = int(user_id_str)
            query = select(User).where(User.id == user_id)
            result = await db.execute(query)
            user = result.scalar_one_or_none()
        except (ValueError, TypeError):
            user = None

        if not user:
            return False

        # Mark as verified
        user.is_verified = True
        await db.commit()
        
        # Remove OTP from Redis
        await cache.delete(otp_key)
        
        logger.info("email_verified_successfully", user_id=user.id)
        return True

    @staticmethod
    async def forgot_password(db: AsyncSession, email: str) -> bool:
        """
        Initiates password reset flow by checking user presence,
        generating a 6-digit OTP, and caching it in Redis.
        """
        query = select(User).where(User.email == email)
        result = await db.execute(query)
        user = result.scalar_one_or_none()

        if not user:
            # We return True to prevent user enumeration attacks, but do not cache any token.
            logger.warning("forgot_password_email_not_found_ignored", email=email)
            return True

        # Generate 6-digit OTP code
        otp_code = f"{random.randint(100000, 999999)}"
        reset_key = f"reset_password:{email}"
        await cache.set(reset_key, otp_code, expire=900)  # 15 minutes

        # Log OTP to the console for testing/debugging
        logger.info("password_reset_flow_initiated", email=email, otp=otp_code)
        
        # Send password reset email via NotificationService
        try:
            await NotificationService.send_password_reset_otp(email, otp_code)
        except Exception as e:
            logger.error("forgot_password_email_failed_sending", email=email, error=str(e))
            
        return True

    @staticmethod
    async def reset_password(db: AsyncSession, email: str, otp: str, new_password: str) -> bool:
        """
        Verifies the password reset OTP and updates the user's password.
        """
        if len(new_password) < 8:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Password must be at least 8 characters long"
            )

        # Check if OTP matches
        reset_key = f"reset_password:{email}"
        cached_otp = await cache.get(reset_key)
        
        if not cached_otp or cached_otp != otp:
            logger.warning("password_reset_failed_invalid_otp", email=email)
            return False

        query = select(User).where(User.email == email)
        result = await db.execute(query)
        user = result.scalar_one_or_none()

        if not user:
            logger.warning("password_reset_failed_user_not_found", email=email)
            return False

        # Update user's password
        user.hashed_password = get_password_hash(new_password)
        await db.commit()

        # Remove OTP from Redis cache
        await cache.delete(reset_key)

        logger.info("password_reset_successful", email=email)
        return True

