import os
import uuid
import datetime
import json
import re
from decimal import Decimal
from typing import List, Optional, Dict, Any
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from sqlalchemy.orm import selectinload
from sqlalchemy import func
from fastapi import UploadFile, HTTPException, status

from app.schemas.lab_report import (
    LabReportResponse, LabBiomarkerResponse, FileTypeEnum, ReportStatusEnum, BiomarkerStatusEnum,
    LabReportUploadResponse, LabBiomarkerStatusResponse, LabReportAiAnalysis, LabReportAnomaly,
    LabReportStatusResponse, LabReportListResponse
)
from app.models.lab_report import LabReport, LabBiomarker
from app.models.user import User, UserHealthProfile
from app.parsers.pdf_parser import PDFParser
from app.parsers.ocr_parser import OCRParser
from app.parsers.biomarker_extractor import BiomarkerExtractor
from app.ai.engine import ai_engine
from app.rag.retriever import Retriever
from app.rag.context_assembler import ContextAssembler
from app.utils.logger import logger
from app.config import settings

UPLOAD_DIR = os.path.abspath(r"e:\MedAssistAi\backend\data\uploads")

def extract_json_payload(text: str) -> Dict[str, Any]:
    """Helper to extract JSON objects from LLM response text, stripping markdown wrappers."""
    cleaned = text.strip()
    try:
        return json.loads(cleaned)
    except json.JSONDecodeError:
        pass

    block_match = re.search(r"```(?:json)?\s*(\{.*?\})\s*```", cleaned, re.DOTALL)
    if block_match:
        try:
            return json.loads(block_match.group(1).strip())
        except json.JSONDecodeError:
            pass

    first_brace = cleaned.find("{")
    last_brace = cleaned.rfind("}")
    if first_brace != -1 and last_brace != -1 and last_brace > first_brace:
        try:
            return json.loads(cleaned[first_brace:last_brace+1].strip())
        except json.JSONDecodeError:
            pass

    raise ValueError("Failed to extract JSON object from LLM response")


class LabReportService:
    @staticmethod
    async def create_pending_report(
        db: AsyncSession,
        user_id: int,
        file: UploadFile,
        report_date: Optional[datetime.date] = None,
        notes: Optional[str] = None
    ) -> LabReport:
        """
        Saves the file to disk and inserts an initial 'processing' report record.
        """
        os.makedirs(UPLOAD_DIR, exist_ok=True)
        content = await file.read()
        file_size = len(content)

        file_ext = os.path.splitext(file.filename)[1].lower()
        if file_ext in (".jpeg", ".jpg"):
            file_type = FileTypeEnum.jpeg
        elif file_ext == ".png":
            file_type = FileTypeEnum.png
        elif file_ext == ".pdf":
            file_type = FileTypeEnum.pdf
        else:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unsupported file format: {file_ext}. Use PDF, JPEG, or PNG."
            )

        # Validate MIME type
        allowed_mime_types = ["application/pdf", "image/png", "image/jpeg"]
        if file.content_type not in allowed_mime_types:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unsupported MIME type: {file.content_type}. Only PDF, PNG, and JPEG are allowed."
            )

        # Enforce max 10MB file size limit
        if file_size > 10 * 1024 * 1024:  # 10MB
            raise HTTPException(
                status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
                detail="File size exceeds maximum limit of 10MB."
            )

        # Validate magic bytes
        if len(content) < 4:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="File is empty or corrupted."
            )

        magic_bytes = content[:4]
        if file_ext == ".pdf":
            if not magic_bytes.startswith(b"%PDF"):
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="Invalid PDF file signature."
                )
        elif file_ext == ".png":
            if not magic_bytes.startswith(b"\x89PNG"):
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="Invalid PNG file signature."
                )
        elif file_ext in (".jpeg", ".jpg"):
            if not content.startswith(b"\xff\xd8\xff"):
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail="Invalid JPEG file signature."
                )

        report_uuid = str(uuid.uuid4())
        local_filename = f"{report_uuid}{file_ext}"
        file_path = os.path.join(UPLOAD_DIR, local_filename)

        try:
            from cryptography.fernet import Fernet
            fernet = Fernet(settings.FILE_ENCRYPTION_KEY.encode())
            encrypted_content = fernet.encrypt(content)
            with open(file_path, "wb") as f:
                f.write(encrypted_content)
        except Exception as io_err:
            logger.error("failed_to_save_uploaded_file", path=file_path, error=str(io_err))
            raise HTTPException(
                status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
                detail="Could not save uploaded file to disk"
            )

        db_report = LabReport(
            uuid=report_uuid,
            user_id=user_id,
            file_path=file_path,
            file_name=file.filename,
            file_type=file_type.value,
            file_size_bytes=file_size,
            ocr_required=(file_type != FileTypeEnum.pdf),
            report_date=report_date or datetime.date.today(),
            status=ReportStatusEnum.processing.value,
            summary=notes or "Processing uploaded file..."
        )
        db.add(db_report)
        await db.commit()
        await db.refresh(db_report)
        
        logger.info("pending_lab_report_created", report_id=db_report.id, uuid=report_uuid)
        return db_report

    @staticmethod
    async def async_analyze_report(
        db: AsyncSession,
        report_uuid: str,
        user_id: int
    ) -> None:
        """
        Background execution pipeline for extraction and AI interpretation.
        Runs inside the Celery worker thread context.
        """
        query = select(LabReport).where(LabReport.uuid == report_uuid, LabReport.user_id == user_id)
        res = await db.execute(query)
        db_report = res.scalar_one_or_none()
        if not db_report:
            logger.error("celery_analyze_report_missing_record", uuid=report_uuid)
            return

        try:
            # 1. Read file from disk and decrypt (HIPAA Encryption-at-Rest)
            with open(db_report.file_path, "rb") as f:
                encrypted_content = f.read()
            
            from cryptography.fernet import Fernet
            fernet = Fernet(settings.FILE_ENCRYPTION_KEY.encode())
            content = fernet.decrypt(encrypted_content)

            # 2. Extract Text
            extracted_text = ""
            ocr_required = db_report.ocr_required
            
            if db_report.file_type == "pdf":
                parsed_pdf = PDFParser.parse_pdf(content)
                extracted_text = parsed_pdf["full_text"]
                ocr_required = parsed_pdf["ocr_applied"]
            else:
                extracted_text = OCRParser.extract_text_from_image(content)
                ocr_required = True

            db_report.extracted_text = extracted_text
            db_report.ocr_required = ocr_required

            # 3. Parse Biomarkers
            biomarkers_data = BiomarkerExtractor.extract(extracted_text)

            # 4. Load Patient Profile
            query_user = select(User).where(User.id == user_id)
            res_user = await db.execute(query_user)
            user_record = res_user.scalar_one_or_none()
            
            patient_info = {
                "age": "N/A",
                "gender": "U",
                "chronic_conditions": "None",
                "allergies": "None"
            }
            if user_record:
                if user_record.date_of_birth:
                    today = datetime.date.today()
                    dob = user_record.date_of_birth
                    age = today.year - dob.year - ((today.month, today.day) < (dob.month, dob.day))
                    patient_info["age"] = age
                patient_info["gender"] = user_record.gender
                
                query_profile = select(UserHealthProfile).where(UserHealthProfile.user_id == user_id)
                res_profile = await db.execute(query_profile)
                profile_record = res_profile.scalar_one_or_none()
                if profile_record:
                    if profile_record.chronic_conditions:
                        patient_info["chronic_conditions"] = ", ".join(profile_record.chronic_conditions)
                    if profile_record.allergies:
                        patient_info["allergies"] = ", ".join(profile_record.allergies)

            # 5. Retrieve Guidelines for Abnormal Values
            abnormal_names = [b["name"] for b in biomarkers_data if b["status"] != "normal"]
            retrieved_chunks = []
            if abnormal_names:
                guidelines_query = " ".join(abnormal_names)
                _, retrieved_chunks = await Retriever.retrieve_detailed(
                    query=f"abnormal biomarker reference ranges: {guidelines_query}",
                    top_k=4,
                    collection_name="medical_en"
                )

            # 6. AI Structured Interpretation
            assembler = ContextAssembler()
            assembled_prompt = await assembler.assemble(
                mode="lab",
                chunks=retrieved_chunks,
                question="Interpret the abnormal biomarker values and provide key findings.",
                biomarkers=biomarkers_data,
                patient_info=patient_info
            )

            system_instruction = (
                "You are a clinical report interpretation agent. Interpret the biomarker results.\n"
                "You must respond in valid JSON format ONLY with the following keys:\n"
                "{\n"
                '  "summary": "A concise summary paragraph interpreting the lab findings.",\n'
                '  "key_findings": ["First main finding...", "Second main finding..."],\n'
                '  "recommendations": ["First recommended action...", "Second recommended action..."]\n'
                "}"
            )

            messages = [{"role": "user", "content": assembled_prompt.text}]
            ai_response_raw, model_used = await ai_engine.generate_chat(
                messages=messages,
                system_prompt=system_instruction
            )

            # Parse JSON Output
            try:
                structured_data = extract_json_payload(ai_response_raw)
                
                # Check for preferred language translation
                pref_lang = user_record.preferred_lang if user_record else "en"
                if pref_lang and pref_lang != "en":
                    from app.services.translation_service import TranslationService
                    if "summary" in structured_data and structured_data["summary"]:
                        structured_data["summary"] = await TranslationService.translate(
                            structured_data["summary"], target_lang=pref_lang, source_lang="en"
                        )
                    if "key_findings" in structured_data and structured_data["key_findings"]:
                        structured_data["key_findings"] = [
                            await TranslationService.translate(kf, target_lang=pref_lang, source_lang="en")
                            for kf in structured_data["key_findings"]
                        ]
                    if "recommendations" in structured_data and structured_data["recommendations"]:
                        structured_data["recommendations"] = [
                            await TranslationService.translate(rec, target_lang=pref_lang, source_lang="en")
                            for rec in structured_data["recommendations"]
                        ]

                db_report.summary = structured_data.get("summary", "Interpretation complete.")
                # Save structured findings as serialized JSON in ai_analysis column
                db_report.ai_analysis = json.dumps(structured_data)
            except Exception as json_err:
                logger.warning("failed_to_extract_structured_ai_json_falling_back", error=str(json_err))
                
                pref_lang = user_record.preferred_lang if user_record else "en"
                final_raw_response = ai_response_raw
                if pref_lang and pref_lang != "en":
                    from app.services.translation_service import TranslationService
                    final_raw_response = await TranslationService.translate(
                        ai_response_raw, target_lang=pref_lang, source_lang="en"
                    )
                
                db_report.summary = final_raw_response[:300].split("\n")[0]
                fallback_data = {
                    "summary": db_report.summary,
                    "key_findings": [final_raw_response],
                    "recommendations": ["Consult a medical physician to review the report details."]
                }
                
                if pref_lang and pref_lang != "en":
                    from app.services.translation_service import TranslationService
                    fallback_data["recommendations"] = [
                        await TranslationService.translate(rec, target_lang=pref_lang, source_lang="en")
                        for rec in fallback_data["recommendations"]
                    ]
                db_report.ai_analysis = json.dumps(fallback_data)

            db_report.status = ReportStatusEnum.done.value
            db_report.lab_name = "Extracted Laboratory"
            
            # Save individual biomarkers
            for bio in biomarkers_data:
                db_bio = LabBiomarker(
                    lab_report_id=db_report.id,
                    name=bio["name"],
                    value=Decimal(str(bio["value"])) if bio["value"] is not None else None,
                    unit=bio["unit"],
                    reference_low=Decimal(str(bio["reference_low"])) if bio["reference_low"] is not None else None,
                    reference_high=Decimal(str(bio["reference_high"])) if bio["reference_high"] is not None else None,
                    status=bio["status"],
                    flag=bio["flag"]
                )
                db.add(db_bio)

            await db.commit()
            logger.info("celery_lab_report_pipeline_done", uuid=report_uuid)

        except Exception as process_err:
            logger.error("celery_lab_report_processing_failed", uuid=report_uuid, error=str(process_err))
            db_report.status = ReportStatusEnum.failed.value
            db_report.summary = f"Failed to analyze report: {str(process_err)}"
            await db.commit()

    @staticmethod
    async def get_report_status(
        db: AsyncSession,
        user_id: int,
        report_uuid: str
    ) -> LabReportStatusResponse:
        """
        Polls the status of the lab report and extracts key findings/anomalies if done.
        """
        # Check if report_uuid is a numeric ID
        is_int = False
        try:
            int_id = int(report_uuid)
            is_int = True
        except ValueError:
            pass

        query = select(LabReport).options(selectinload(LabReport.biomarkers))
        if is_int:
            query = query.where(
                LabReport.id == int_id,
                LabReport.user_id == user_id,
                LabReport.is_deleted == False
            )
        else:
            query = query.where(
                LabReport.uuid == report_uuid,
                LabReport.user_id == user_id,
                LabReport.is_deleted == False
            )
        res = await db.execute(query)
        report = res.scalar_one_or_none()
        if not report:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Lab report not found"
            )

        if report.status != ReportStatusEnum.done.value:
            return LabReportStatusResponse(
                status=report.status,
                report_id=report.uuid,
                file_name=report.file_name,
                file_type=report.file_type,
                biomarkers=[],
                summary=report.summary,
                ai_analysis=None,
                anomalies=[]
            )

        # Map Biomarkers
        biomarker_list = []
        anomalies_list = []
        for bio in report.biomarkers:
            val_float = float(bio.value) if bio.value is not None else None
            biomarker_list.append(
                LabBiomarkerStatusResponse(
                    name=bio.name,
                    value=val_float,
                    unit=bio.unit,
                    status=bio.status,
                    flag=bio.flag,
                    reference_low=float(bio.reference_low) if bio.reference_low is not None else None,
                    reference_high=float(bio.reference_high) if bio.reference_high is not None else None
                )
            )
            # Scan for anomalies
            if bio.status != "normal":
                finding_str = "Below normal" if bio.status == "low" else "Above normal"
                if bio.status == "critical":
                    finding_str = "Critical value"
                
                anomalies_list.append(
                    LabReportAnomaly(
                        marker=bio.name,
                        finding=f"{finding_str} ({val_float} {bio.unit})",
                        severity="critical" if bio.status == "critical" else "moderate"
                    )
                )

        # Parse AI Analysis JSON
        ai_data = None
        if report.ai_analysis:
            try:
                parsed = json.loads(report.ai_analysis)
                ai_data = LabReportAiAnalysis(
                    key_findings=parsed.get("key_findings", []),
                    recommendations=parsed.get("recommendations", [])
                )
            except Exception:
                ai_data = LabReportAiAnalysis(
                    key_findings=[report.ai_analysis],
                    recommendations=[]
                )

        return LabReportStatusResponse(
            status=report.status,
            report_id=report.uuid,
            file_name=report.file_name,
            file_type=report.file_type,
            biomarkers=biomarker_list,
            summary=report.summary,
            ai_analysis=ai_data,
            anomalies=anomalies_list
        )

    @staticmethod
    async def get_report_file(
        db: AsyncSession,
        user_id: int,
        report_uuid: str
    ) -> tuple[bytes, str, str]:
        """
        Retrieves, decrypts, and returns the lab report file contents, filename, and file type.
        """
        # Check if report_uuid is a numeric ID
        is_int = False
        try:
            int_id = int(report_uuid)
            is_int = True
        except ValueError:
            pass

        if is_int:
            query = select(LabReport).where(
                LabReport.id == int_id,
                LabReport.user_id == user_id,
                LabReport.is_deleted == False
            )
        else:
            query = select(LabReport).where(
                LabReport.uuid == report_uuid,
                LabReport.user_id == user_id,
                LabReport.is_deleted == False
            )
        res = await db.execute(query)
        report = res.scalar_one_or_none()
        if not report:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Lab report not found"
            )

        if not report.file_path or not os.path.exists(report.file_path):
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="File not found on disk"
            )

        try:
            with open(report.file_path, "rb") as f:
                encrypted_content = f.read()

            from cryptography.fernet import Fernet
            fernet = Fernet(settings.FILE_ENCRYPTION_KEY.encode())
            content = fernet.decrypt(encrypted_content)
            return content, report.file_name, report.file_type
        except Exception as e:
            logger.error("failed_to_decrypt_file_for_download", path=report.file_path, error=str(e))
            raise HTTPException(
                status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
                detail="Failed to retrieve decrypted file content"
            )

    @staticmethod
    async def list_reports(
        db: AsyncSession,
        user_id: int,
        page: int = 1,
        page_size: int = 20
    ) -> LabReportListResponse:
        """
        Lists all active non-deleted lab reports for a user.
        """
        offset = (page - 1) * page_size
        
        # Total Count
        count_q = select(func.count(LabReport.id)).where(LabReport.user_id == user_id, LabReport.is_deleted == False)
        count_res = await db.execute(count_q)
        total = count_res.scalar_one()

        # Query Paginated
        query = (
            select(LabReport)
            .options(selectinload(LabReport.biomarkers))
            .where(LabReport.user_id == user_id, LabReport.is_deleted == False)
            .order_by(LabReport.created_at.desc())
            .offset(offset)
            .limit(page_size)
        )
        res = await db.execute(query)
        reports = res.scalars().all()

        items = []
        for r in reports:
            # Map biomarkers
            bios_mapped = []
            for b in r.biomarkers:
                bios_mapped.append(
                    LabBiomarkerResponse(
                        id=b.id,
                        lab_report_id=b.lab_report_id,
                        name=b.name,
                        value=float(b.value) if b.value is not None else None,
                        unit=b.unit,
                        reference_low=float(b.reference_low) if b.reference_low is not None else None,
                        reference_high=float(b.reference_high) if b.reference_high is not None else None,
                        status=BiomarkerStatusEnum(b.status) if b.status else None,
                        flag=b.flag,
                        created_at=b.created_at,
                        updated_at=b.updated_at
                    )
                )
            items.append(
                LabReportResponse(
                    id=r.id,
                    uuid=r.uuid,
                    user_id=r.user_id,
                    file_name=r.file_name,
                    file_type=FileTypeEnum(r.file_type),
                    file_size_bytes=r.file_size_bytes,
                    ocr_required=r.ocr_required,
                    report_date=r.report_date,
                    lab_name=r.lab_name,
                    summary=r.summary,
                    status=ReportStatusEnum(r.status),
                    created_at=r.created_at,
                    updated_at=r.updated_at,
                    biomarkers=bios_mapped
                )
            )

        return LabReportListResponse(items=items, total=total)

    @staticmethod
    async def soft_delete_report(
        db: AsyncSession,
        user_id: int,
        report_uuid: str
    ) -> bool:
        """
        Soft-deletes a lab report in DB and physically removes the file from disk storage.
        """
        # Check if report_uuid is a numeric ID
        is_int = False
        try:
            int_id = int(report_uuid)
            is_int = True
        except ValueError:
            pass

        if is_int:
            query = select(LabReport).where(
                LabReport.id == int_id,
                LabReport.user_id == user_id,
                LabReport.is_deleted == False
            )
        else:
            query = select(LabReport).where(
                LabReport.uuid == report_uuid,
                LabReport.user_id == user_id,
                LabReport.is_deleted == False
            )
        res = await db.execute(query)
        report = res.scalar_one_or_none()
        if not report:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Lab report not found or already deleted"
            )

        # Mark deleted
        report.is_deleted = True
        
        # Delete file from storage
        if report.file_path and os.path.exists(report.file_path):
            try:
                os.remove(report.file_path)
                logger.info("physically_deleted_file_on_soft_delete", path=report.file_path)
            except Exception as e:
                logger.error("failed_to_physically_delete_file", path=report.file_path, error=str(e))

        await db.commit()
        logger.info("lab_report_soft_deleted", uuid=report_uuid, user_id=user_id)
        return True


    # Keep old method for backward compatibility
    @staticmethod
    async def process_report(db: AsyncSession, user_id: int, file: UploadFile) -> LabReportResponse:
        """
        Legacy synchronous wrapper (runs the entire extraction pipeline in a block).
        """
        pending = await LabReportService.create_pending_report(db, user_id, file)
        await LabReportService.async_analyze_report(db, pending.uuid, user_id)
        
        # Re-fetch populated report
        query = (
            select(LabReport)
            .options(selectinload(LabReport.biomarkers))
            .where(LabReport.uuid == pending.uuid)
        )
        res = await db.execute(query)
        r = res.scalar_one()

        bios_mapped = []
        for b in r.biomarkers:
            bios_mapped.append(
                LabBiomarkerResponse(
                    id=b.id,
                    lab_report_id=b.lab_report_id,
                    name=b.name,
                    value=float(b.value) if b.value is not None else None,
                    unit=b.unit,
                    reference_low=float(b.reference_low) if b.reference_low is not None else None,
                    reference_high=float(b.reference_high) if b.reference_high is not None else None,
                    status=BiomarkerStatusEnum(b.status) if b.status else None,
                    flag=b.flag,
                    created_at=b.created_at,
                    updated_at=b.updated_at
                )
            )

        return LabReportResponse(
            id=r.id,
            uuid=r.uuid,
            user_id=r.user_id,
            file_name=r.file_name,
            file_type=FileTypeEnum(r.file_type),
            file_size_bytes=r.file_size_bytes,
            ocr_required=r.ocr_required,
            report_date=r.report_date,
            lab_name=r.lab_name,
            summary=r.summary,
            status=ReportStatusEnum(r.status),
            created_at=r.created_at,
            updated_at=r.updated_at,
            biomarkers=bios_mapped
        )
