from typing import Dict, List, Any, Optional
import io
import fitz  # PyMuPDF
from PIL import Image
from app.parsers.ocr_parser import OCRParser
from app.utils.logger import logger

class PDFParser:
    @staticmethod
    def parse_pdf(pdf_bytes: bytes, ocr_min_char_threshold: int = 50) -> Dict[str, Any]:
        """
        Parses a PDF from bytes, extracting text and tables page-by-page.
        Falls back to OCR on rendered page images if text length is below the threshold.
        
        Returns:
            Dict containing:
                "total_pages": int
                "ocr_applied": bool
                "pages": List[Dict] with structure:
                    {
                        "page_number": int,
                        "text": str,
                        "tables": List[List[List[str]]],
                        "is_ocr": bool
                    }
                "full_text": str
        """
        result = {
            "total_pages": 0,
            "ocr_applied": False,
            "pages": [],
            "full_text": ""
        }
        
        try:
            doc = fitz.open(stream=pdf_bytes, filetype="pdf")
            result["total_pages"] = len(doc)
            
            full_text_parts = []
            
            for page_num in range(len(doc)):
                page = doc.load_page(page_num)
                text = page.get_text().strip()
                
                # Table Extraction
                tables = []
                try:
                    tabs = page.find_tables()
                    for t in tabs:
                        tables.append(t.extract())
                except Exception as table_err:
                    logger.warning("pdf_table_extraction_warning", page=page_num, error=str(table_err))
                
                is_ocr = False
                # If text on the page is minimal, it is likely a scanned document
                if len(text) < ocr_min_char_threshold:
                    logger.info("pdf_page_ocr_trigger", page=page_num, char_count=len(text))
                    try:
                        # Render page into high-quality image bytes (150 DPI) for OCR
                        pix = page.get_pixmap(dpi=150)
                        image_data = pix.tobytes("png")
                        img = Image.open(io.BytesIO(image_data))
                        
                        text = OCRParser.extract_text_from_pil_image(img)
                        is_ocr = True
                        result["ocr_applied"] = True
                    except Exception as ocr_err:
                        logger.error("pdf_page_ocr_failed", page=page_num, error=str(ocr_err))
                
                page_data = {
                    "page_number": page_num + 1,
                    "text": text,
                    "tables": tables,
                    "is_ocr": is_ocr
                }
                
                result["pages"].append(page_data)
                full_text_parts.append(text)
                
            doc.close()
            result["full_text"] = "\n\n".join(full_text_parts)
            
        except Exception as e:
            logger.error("pdf_parsing_failed", error=str(e))
            raise e
            
        return result

    @staticmethod
    def extract_text(pdf_bytes: bytes) -> str:
        """
        Simple backward-compatible method that extracts and returns full text from the PDF.
        """
        parsed = PDFParser.parse_pdf(pdf_bytes)
        return parsed["full_text"]
