import uuid
import bcrypt
from datetime import datetime, timezone, timedelta
from typing import Any, Union, Optional
from jose import jwt, JWTError
from pydantic import BaseModel, ValidationError
from app.config import settings
from app.utils.logger import logger

class PasswordContext:
    """
    Custom password context using bcrypt directly to avoid passlib compatibility bugs 
    in Python 3.13, while strictly enforcing 12 rounds of bcrypt and timing-safe checks.
    """
    def __init__(self, rounds: int = 12):
        self.rounds = rounds

    def hash(self, secret: str) -> str:
        """Hash a password using bcrypt with 12 rounds."""
        # bcrypt requires password to be under 72 bytes, so we truncate it if it is longer
        encoded = secret.encode("utf-8")
        if len(encoded) > 72:
            encoded = encoded[:72]
        salt = bcrypt.gensalt(rounds=self.rounds)
        return bcrypt.hashpw(encoded, salt).decode("utf-8")

    def verify(self, secret: str, hash_str: str) -> bool:
        """Verify a password against a hash in a timing-safe manner."""
        try:
            encoded_secret = secret.encode("utf-8")
            if len(encoded_secret) > 72:
                encoded_secret = encoded_secret[:72]
            encoded_hash = hash_str.encode("utf-8")
            return bcrypt.checkpw(encoded_secret, encoded_hash)
        except Exception as e:
            logger.error("bcrypt_verification_error", error=str(e))
            return False

# Enforce bcrypt with 12 rounds
pwd_context = PasswordContext(rounds=12)

class TokenPayload(BaseModel):
    sub: str
    jti: str
    exp: datetime
    type: str = "access"
    user_id: Optional[int] = None
    uuid: Optional[str] = None
    role: Optional[str] = None
    email: Optional[str] = None

def create_access_token(
    user_id: int,
    uuid_str: str,
    role: str,
    email: str,
    expires_delta: Optional[timedelta] = None
) -> str:
    """
    Generates a secure JWT authentication token (access) containing 
    user_id, uuid, role, email, and a unique token identifier (jti) for blacklist tracking.
    """
    if expires_delta:
        expire = datetime.now(timezone.utc) + expires_delta
    else:
        expire = datetime.now(timezone.utc) + timedelta(minutes=settings.ACCESS_TOKEN_EXPIRE_MINUTES)
        
    to_encode = {
        "exp": int(expire.timestamp()),
        "sub": str(user_id),
        "user_id": user_id,
        "uuid": uuid_str,
        "role": role,
        "email": email,
        "jti": str(uuid.uuid4()),
        "type": "access"
    }
    
    encoded_jwt = jwt.encode(to_encode, settings.SECRET_KEY, algorithm="HS256")
    return encoded_jwt

def create_refresh_token(subject: Union[str, Any], expires_delta: Optional[timedelta] = None) -> str:
    """
    Generates a secure JWT refresh token containing a subject (sub),
    a unique token identifier (jti), and type 'refresh'.
    """
    if expires_delta:
        expire = datetime.now(timezone.utc) + expires_delta
    else:
        expire = datetime.now(timezone.utc) + timedelta(days=settings.REFRESH_TOKEN_EXPIRE_DAYS)
        
    to_encode = {
        "exp": int(expire.timestamp()),
        "sub": str(subject),
        "jti": str(uuid.uuid4()),
        "type": "refresh"
    }
    
    encoded_jwt = jwt.encode(to_encode, settings.SECRET_KEY, algorithm="HS256")
    return encoded_jwt

def decode_access_token(token: str) -> TokenPayload:
    """
    Decodes and validates a JWT token.
    Raises JWTError on verification or expiration failures, and ValidationError if schemas mismatch.
    """
    try:
        payload = jwt.decode(token, settings.SECRET_KEY, algorithms=["HS256"])
        # Cast timestamp back to datetime for schema validation
        payload["exp"] = datetime.fromtimestamp(payload["exp"], timezone.utc)
        if "type" not in payload:
            payload["type"] = "access"
        return TokenPayload(**payload)
    except (JWTError, ValidationError) as e:
        logger.warning("jwt_token_decoding_failed", error=str(e))
        raise e

def verify_password(plain_password: str, hashed_password: str) -> bool:
    """Verifies a plain password against a bcrypt hash using PasswordContext (timing-safe)."""
    return pwd_context.verify(plain_password, hashed_password)

def get_password_hash(password: str) -> str:
    """Hashes a password using PasswordContext with 12 rounds of bcrypt."""
    return pwd_context.hash(password)
