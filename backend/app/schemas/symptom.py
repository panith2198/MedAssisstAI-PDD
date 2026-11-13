from pydantic import BaseModel, Field
from datetime import datetime
from typing import List, Optional, Any, Dict
from enum import Enum

class UrgencyLevelEnum(str, Enum):
    low = "low"
    medium = "medium"
    high = "high"
    emergency = "emergency"

# --- Old Symptom Check Schemas (kept for backward compatibility) ---

class SymptomAnalyzeRequest(BaseModel):
    input_text: str = Field(..., min_length=1, description="Raw text describing user's symptoms")
    preferred_lang: Optional[str] = Field("en", min_length=2, max_length=10)

class SymptomAnalyzeResponse(BaseModel):
    id: int
    uuid: str
    user_id: int
    input_text: str
    input_language: str
    translated_text: Optional[str] = None
    symptoms_extracted: List[Dict[str, Any]] = Field(..., description="List of parsed symptom metadata objects")
    differential_diagnoses: List[Dict[str, Any]] = Field(..., description="Ranked differential diagnosis lists")
    urgency_level: UrgencyLevelEnum
    advice: str
    rag_chunks_used: Optional[List[str]] = None
    model_used: str
    latency_ms: Optional[int] = None
    created_at: datetime
    updated_at: datetime

    class Config:
        from_attributes = True


# --- New Symptom Checker Schemas matching Specifications ---

class SymptomCheckerIdentified(BaseModel):
    name: str
    icd10: str

class SymptomCheckerDifferential(BaseModel):
    condition: str
    probability: str
    icd10: str

class SymptomCheckerAnalyzeRequest(BaseModel):
    text: str = Field(..., min_length=1, description="User described symptoms")
    language: str = Field("en", min_length=2, max_length=10, description="Preferred language code, e.g., en, hi")
    include_history: bool = Field(True, description="Whether to include user's recent check history")
    urgency_check: bool = Field(True, description="Whether to compute an urgency assessment")

class SymptomCheckerAnalyzeResponse(BaseModel):
    check_id: str
    text: str
    created_at: Optional[datetime] = None
    urgency: str
    urgency_reason: Optional[str] = None
    symptoms_identified: List[SymptomCheckerIdentified]
    differential_diagnoses: List[SymptomCheckerDifferential]
    advice: str
    when_to_seek_care: str
    disclaimer: str
    response_language: str

    class Config:
        from_attributes = True

class SymptomHistoryResponse(BaseModel):
    items: List[SymptomCheckerAnalyzeResponse]
    total: int
    page: int
    page_size: int
    pageSize: int
    has_next_page: bool
    hasNextPage: bool
