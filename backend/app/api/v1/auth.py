from typing import Optional
from fastapi import APIRouter, Depends, HTTPException, status, Request, Response
from sqlalchemy.ext.asyncio import AsyncSession
from app.dependencies import get_db, oauth2_scheme
from app.schemas.auth import (
    UserRegister, UserRegisterResponse,
    UserLogin, UserLoginResponse,
    TokenRefreshRequest, TokenRefreshResponse,
    VerifyEmailRequest, VerifyEmailResponse,
    ForgotPasswordRequest, ForgotPasswordResponse,
    ResetPasswordRequest, ResetPasswordResponse,
    LogoutResponse
)
from app.services.auth_service import AuthService
from app.core.limiter import limiter

router = APIRouter()

@router.post("/register", response_model=UserRegisterResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def register(
    request: Request,
    response: Response,
    user_data: UserRegister,
    db: AsyncSession = Depends(get_db)
):
    """
    Register a new user account, return details + tokens, 
    and store the refresh token in a secure httpOnly cookie.
    """
    res_data = await AuthService.register_user(db, user_data)
    response.set_cookie(
        key="refresh_token",
        value=res_data.refresh_token,
        httponly=True,
        secure=True,
        samesite="lax",
        max_age=7 * 24 * 60 * 60
    )
    return res_data

@router.post("/login", response_model=UserLoginResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def login(
    request: Request,
    response: Response,
    login_data: UserLogin,
    db: AsyncSession = Depends(get_db)
):
    """
    Authenticate with email/password, return access token,
    and set the refresh token in a secure httpOnly cookie.
    """
    res_data = await AuthService.login_user(db, login_data.email, login_data.password)
    response.set_cookie(
        key="refresh_token",
        value=res_data.refresh_token,
        httponly=True,
        secure=True,
        samesite="lax",
        max_age=7 * 24 * 60 * 60
    )
    return res_data

@router.post("/refresh", response_model=TokenRefreshResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def refresh(
    request: Request,
    response: Response,
    refresh_data: Optional[TokenRefreshRequest] = None,
    db: AsyncSession = Depends(get_db)
):
    """
    Exchange a refresh token for a new access token and a rotated refresh token.
    Supports token inside request body, Bearer token in the Authorization header, or cookie.
    """
    token = None
    # 1. Try to extract from the JSON request body
    if refresh_data and refresh_data.refresh_token:
        token = refresh_data.refresh_token
    else:
        # 2. Try to extract from the Authorization header
        auth_header = request.headers.get("Authorization")
        if auth_header and auth_header.startswith("Bearer "):
            token = auth_header.split(" ", 1)[1]
        else:
            # 3. Try to extract from cookies
            token = request.cookies.get("refresh_token")

    if not token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Refresh token required in JSON body, Authorization header, or cookie"
        )
        
    access_token, new_refresh_token, expires_in = await AuthService.refresh_tokens(db, token)
    
    # Set the rotated refresh token cookie
    response.set_cookie(
        key="refresh_token",
        value=new_refresh_token,
        httponly=True,
        secure=True,
        samesite="lax",
        max_age=7 * 24 * 60 * 60
    )
    
    return TokenRefreshResponse(
        access_token=access_token,
        expires_in=expires_in
    )

@router.post("/logout", response_model=LogoutResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def logout(
    request: Request,
    response: Response,
    token: str = Depends(oauth2_scheme),
    db: AsyncSession = Depends(get_db)
):
    """Invalidate current active token by blacklisting it in Redis and removing refresh tokens."""
    success = await AuthService.logout_user(db, token)
    if not success:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Failed to invalidate token (it may already be expired)"
        )
    # Clear the refresh token cookie
    response.delete_cookie(
        key="refresh_token",
        httponly=True,
        secure=True,
        samesite="lax"
    )
    return LogoutResponse(message="Logged out successfully")

@router.post("/verify-email", response_model=VerifyEmailResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def verify_email(
    request: Request,
    payload: VerifyEmailRequest,
    db: AsyncSession = Depends(get_db)
):
    """Verify email via a 6-digit OTP code sent/logged during registration."""
    success = await AuthService.verify_email(db, payload.token)
    if not success:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Invalid or expired verification token"
        )
    return VerifyEmailResponse(message="Email verified")

@router.post("/forgot-password", response_model=ForgotPasswordResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def forgot_password(
    request: Request,
    payload: ForgotPasswordRequest,
    db: AsyncSession = Depends(get_db)
):
    """Initiate password reset flow by caching reset OTP mapping in Redis."""
    await AuthService.forgot_password(db, payload.email)
    return ForgotPasswordResponse(message="Reset code sent if email exists")

@router.post("/reset-password", response_model=ResetPasswordResponse, status_code=status.HTTP_200_OK)
@limiter.limit("30/minute")
async def reset_password(
    request: Request,
    payload: ResetPasswordRequest,
    db: AsyncSession = Depends(get_db)
):
    """Reset password via email and 6-digit OTP code."""
    success = await AuthService.reset_password(
        db=db,
        email=payload.email,
        otp=payload.otp,
        new_password=payload.new_password
    )
    if not success:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Invalid or expired reset password OTP code"
        )
    return ResetPasswordResponse(message="Password reset successfully")

