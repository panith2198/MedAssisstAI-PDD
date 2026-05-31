from typing import AsyncGenerator
from fastapi import Depends, HTTPException, status
from fastapi.security import OAuth2PasswordBearer
from jose import JWTError
from pydantic import ValidationError
from sqlalchemy.ext.asyncio import AsyncSession
from app.db.session import AsyncSessionLocal
from app.models.user import User
from app.services.user_service import UserService
from app.core.security import decode_access_token
from app.utils.cache import cache
from app.ai.engine import AIEngine
from app.rag.hybrid_retriever import HybridRetriever
from app.utils.logger import logger

# Initialize shared singleton instances for dependency injection
_ai_engine = AIEngine()
_retriever = HybridRetriever()

oauth2_scheme = OAuth2PasswordBearer(tokenUrl="/api/v1/auth/login")

async def get_db() -> AsyncGenerator[AsyncSession, None]:
    """
    FastAPI dependency for obtaining async database sessions.
    Rolls back automatically on exceptions and manages clean lifecycle close.
    """
    async with AsyncSessionLocal() as session:
        try:
            yield session
            await session.commit()
        except Exception as e:
            await session.rollback()
            logger.error("database_session_transaction_failed_rolled_back", error=str(e))
            raise e

async def get_current_user(
    db: AsyncSession = Depends(get_db),
    token: str = Depends(oauth2_scheme)
) -> User:
    """
    Retrieves the currently authenticated user by decoding the JWT access token,
    checking if the JTI is blacklisted (logged out), and loading the record.
    """
    credentials_exception = HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="Could not validate credentials",
        headers={"WWW-Authenticate": "Bearer"},
    )
    
    # 1. Decode and validate token signatures & expiration times
    try:
        payload = decode_access_token(token)
    except (JWTError, ValidationError):
        raise credentials_exception

    # 2. Check token revocation blacklist in Redis
    is_revoked = await cache.is_blacklisted(payload.jti)
    if is_revoked:
        logger.warning("revoked_jwt_token_attempt", jti=payload.jti, user_id=payload.sub)
        raise credentials_exception

    # 3. Retrieve user from the database
    try:
        user_id = int(payload.sub)
        user = await UserService.get_by_id(db, user_id)
    except (ValueError, TypeError):
        raise credentials_exception

    if user is None:
        raise credentials_exception
        
    # 4. Check user account active status
    if not user.is_active:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="User account is inactive"
        )
        
    return user

def get_ai_engine() -> AIEngine:
    """Dependency provider for the shared AIEngine orchestrator."""
    return _ai_engine

def get_retriever() -> HybridRetriever:
    """Dependency provider for the shared HybridRetriever orchestrator."""
    return _retriever
