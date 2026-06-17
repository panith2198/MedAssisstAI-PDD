from pydantic import BaseModel, Field
from datetime import datetime, date
from typing import List, Optional
from enum import Enum

class FileTypeEnum(str, Enum):
    pdf = "pdf"
    jpeg = "jpeg"
    png = "png"

class ReportStatusEnum(str, Enum):
    processing = "processing"
    done = "done"
    failed = "failed"

class BiomarkerStatusEnum(str, Enum):
    normal = "normal"
    low = "low"
    high = "high"
    critical = "critical"

# --- Lab Biomarker Schemas ---

class LabBiomarkerBase(BaseModel):
    name: str = Field(..., max_length=100)
    value: Optional[float] = None
    unit: Optional[str] = Field(None, max_length=30)
    reference_low: Optional[float] = None
    reference_high: Optional[float] = None
    status: Optional[BiomarkerStatusEnum] = None
    flag: Optional[str] = Field(None, max_length=10)

class LabBiomarkerResponse(LabBiomarkerBase):
    id: int
    lab_report_id: int
    created_at: datetime
    updated_at: datetime

    class Config:
        from_attributes = True

# Compatibility alias for legacy service layers
class BiomarkerSchema(BaseModel):
    name: str
    value: Optional[float] = None
    unit: Optional[str] = None
    reference_range: Optional[str] = None
    status: Optional[str] = None

    class Config:
        from_attributes = True

# --- Lab Report Schemas ---

class LabReportUpdate(BaseModel):
    report_date: Optional[date] = None
    lab_name: Optional[str] = Field(None, max_length=255)
    summary: Optional[str] = None

class LabReportResponse(BaseModel):
    id: int
    uuid: str
    user_id: int
    file_name: str
    file_type: FileTypeEnum
    file_size_bytes: int
    ocr_required: bool
    report_date: Optional[date] = None
    lab_name: Optional[str] = None
    summary: Optional[str] = None
    status: ReportStatusEnum
    created_at: datetime
    updated_at: datetime
    biomarkers: List[LabBiomarkerResponse] = []

    class Config:
        from_attributes = True


# --- New Lab Report Analyzer Schemas matching Specifications ---

class LabReportUploadResponse(BaseModel):
    report_id: str
    status: str
    message: str
    poll_url: str

class LabBiomarkerStatusResponse(BaseModel):
    name: str
    value: Optional[float] = None
    unit: Optional[str] = None
    status: Optional[str] = None
    flag: Optional[str] = None
    reference_low: Optional[float] = None
    reference_high: Optional[float] = None

class LabReportAiAnalysis(BaseModel):
    key_findings: List[str] = []
    recommendations: List[str] = []

class LabReportAnomaly(BaseModel):
    marker: str
    finding: str
    severity: str

class LabReportStatusResponse(BaseModel):
    status: str
    report_id: str
    file_name: Optional[str] = None
    file_type: Optional[str] = None
    biomarkers: List[LabBiomarkerStatusResponse] = []
    summary: Optional[str] = None
    ai_analysis: Optional[LabReportAiAnalysis] = None
    anomalies: List[LabReportAnomaly] = []

class LabReportListResponse(BaseModel):
    items: List[LabReportResponse]
    total: int

