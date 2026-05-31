from pydantic import BaseModel, EmailStr, Field
from datetime import datetime, date
from typing import Optional, List, Any, Dict
from enum import Enum

class GenderEnum(str, Enum):
    M = "M"
    F = "F"
    O = "O"
    U = "U"

class RoleEnum(str, Enum):
    user = "user"
    admin = "admin"
    doctor = "doctor"

# --- User Health Profile Schemas ---

class UserHealthProfileBase(BaseModel):
    height_cm: Optional[float] = Field(None, ge=30.0, le=300.0, description="Height in centimeters")
    weight_kg: Optional[float] = Field(None, ge=2.0, le=500.0, description="Weight in kilograms")
    blood_group: Optional[str] = Field(None, max_length=5, description="Blood type ABO and Rh factor, e.g. O+")
    allergies: Optional[List[str]] = Field(default_factory=list, description="List of allergy names")
    chronic_conditions: Optional[List[str]] = Field(default_factory=list, description="List of diagnosed conditions")
    current_medications: Optional[List[str]] = Field(default_factory=list, description="List of active medications")
    family_history: Optional[Dict[str, Any]] = Field(default_factory=dict, description="Structured family history tree")

class UserHealthProfileCreate(UserHealthProfileBase):
    pass

class UserHealthProfileUpdate(UserHealthProfileBase):
    pass

class UserHealthProfileResponse(UserHealthProfileBase):
    id: int
    user_id: int
    created_at: datetime
    updated_at: datetime

    class Config:
        from_attributes = True

# --- User Schemas ---

class UserBase(BaseModel):
    email: EmailStr
    full_name: str = Field(..., min_length=2, max_length=200)
    phone: Optional[str] = Field(None, max_length=20, pattern=r"^\+?[1-9]\d{1,14}$", description="E.164 phone format")
    date_of_birth: Optional[date] = None
    gender: GenderEnum = GenderEnum.U
    preferred_lang: str = Field("en", min_length=2, max_length=10)

class UserUpdate(BaseModel):
    full_name: Optional[str] = Field(None, min_length=2, max_length=200)
    phone: Optional[str] = Field(None, max_length=20, pattern=r"^\+?[1-9]\d{1,14}$")
    date_of_birth: Optional[date] = None
    gender: Optional[GenderEnum] = None
    preferred_lang: Optional[str] = Field(None, min_length=2, max_length=10)

class UserResponse(UserBase):
    id: int
    uuid: str
    is_active: bool
    is_verified: bool
    role: RoleEnum
    created_at: datetime
    updated_at: datetime
    health_profile: Optional[UserHealthProfileResponse] = None

    class Config:
        from_attributes = True

class UserUpdateResponse(BaseModel):
    uuid: str
    updated_at: datetime

class HealthProfileUpdateResponse(BaseModel):
    message: str
