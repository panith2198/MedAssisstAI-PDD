from sqlalchemy import Column, BigInteger, String, Boolean, Date, Enum, DECIMAL, ForeignKey, Integer, Text
from sqlalchemy.dialects.mysql import CHAR, LONGTEXT
from sqlalchemy.orm import relationship
from app.db.base import Base, TimestampMixin

class LabReport(Base, TimestampMixin):
    __tablename__ = "lab_reports"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)

    user = relationship("User", back_populates="lab_reports")
    file_path = Column(String(512), nullable=False)
    file_name = Column(String(255), nullable=False)
    file_type = Column(Enum('pdf', 'jpeg', 'png', name='file_type_enum'), nullable=False)
    file_size_bytes = Column(Integer, nullable=False)
    ocr_required = Column(Boolean, default=False, nullable=False)
    extracted_text = Column(Text().with_variant(LONGTEXT, "mysql"), nullable=True)
    report_date = Column(Date, nullable=True)
    lab_name = Column(String(255), nullable=True)
    ai_analysis = Column(Text().with_variant(LONGTEXT, "mysql"), nullable=True)
    summary = Column(Text, nullable=True)
    status = Column(Enum('processing', 'done', 'failed', name='processing_status_enum'), default='processing', nullable=False)
    is_deleted = Column(Boolean, default=False, nullable=False)

    # Relationships
    biomarkers = relationship("LabBiomarker", back_populates="report", cascade="all, delete-orphan")


class LabBiomarker(Base, TimestampMixin):
    __tablename__ = "lab_biomarkers"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    lab_report_id = Column(BigInteger, ForeignKey("lab_reports.id", ondelete="CASCADE"), nullable=False)
    name = Column(String(100), nullable=False)
    value = Column(DECIMAL(12, 4), nullable=True)
    unit = Column(String(30), nullable=True)
    reference_low = Column(DECIMAL(12, 4), nullable=True)
    reference_high = Column(DECIMAL(12, 4), nullable=True)
    status = Column(Enum('normal', 'low', 'high', 'critical', name='biomarker_status_enum'), nullable=True)
    flag = Column(String(10), nullable=True)

    # Relationships
    report = relationship("LabReport", back_populates="biomarkers")
