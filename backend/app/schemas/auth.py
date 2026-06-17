from pydantic import BaseModel, EmailStr, Field
from datetime import date
from typing import Optional
from app.schemas.user import GenderEnum

class UserRegister(BaseModel):
    email: EmailStr
    password: str = Field(..., min_length=8, max_length=128, description="Plaintext password, min 8 characters")
    full_name: str = Field(..., min_length=2, max_length=200, description="Full name of user")
    phone: Optional[str] = Field(None, max_length=20, pattern=r"^\+?[1-9]\d{1,14}$")
    date_of_birth: Optional[date] = None
    gender: GenderEnum = GenderEnum.U
    preferred_lang: str = Field("en", min_length=2, max_length=10)

class UserLogin(BaseModel):
    email: EmailStr
    password: str = Field(..., min_length=8, max_length=128)

class Token(BaseModel):
    access_token: str
    token_type: str = "bearer"

class TokenData(BaseModel):
    user_id: Optional[int] = None
    role: Optional[str] = None

# New response schemas matching specifications exactly
class UserRegData(BaseModel):
    uuid: str
    email: str

class UserRegisterResponse(BaseModel):
    user: UserRegData
    access_token: str
    refresh_token: str
    token_type: str = "Bearer"
    expires_in: int

class UserLoginResponse(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "Bearer"
    expires_in: int

class TokenRefreshRequest(BaseModel):
    refresh_token: Optional[str] = None

class TokenRefreshResponse(BaseModel):
    access_token: str
    expires_in: int

class VerifyEmailRequest(BaseModel):
    token: str

class VerifyEmailResponse(BaseModel):
    message: str

class ForgotPasswordRequest(BaseModel):
    email: EmailStr

class ForgotPasswordResponse(BaseModel):
    message: str

class ResetPasswordRequest(BaseModel):
    email: EmailStr
    otp: str
    new_password: str

class ResetPasswordResponse(BaseModel):
    message: str

class LogoutResponse(BaseModel):
    message: str

