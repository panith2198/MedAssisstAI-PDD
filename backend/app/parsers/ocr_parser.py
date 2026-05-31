import os
import sys
from PIL import Image
from app.utils.logger import logger

class OCRParser:
    _reader = None

    @classmethod
    def get_reader(cls):
        if cls._reader is None:
            import easyocr
            # Suppress logs/warnings by setting verbose=False
            cls._reader = easyocr.Reader(['en'], verbose=False)
        return cls._reader

    @staticmethod
    def extract_text_from_image(image_bytes: bytes) -> str:
        """Extract text from raw image bytes (e.g., JPEG/PNG uploads) using EasyOCR."""
        try:
            reader = OCRParser.get_reader()
            results = reader.readtext(image_bytes, detail=0)
            text = " ".join(results)
            return text.strip()
        except Exception as e:
            logger.error("ocr_image_extraction_failed", error=str(e))
            raise e

    @staticmethod
    def extract_text_from_pil_image(image: Image.Image) -> str:
        """Extract text from a PIL Image object using EasyOCR."""
        import io
        try:
            stream = io.BytesIO()
            image.save(stream, format="JPEG")
            image_bytes = stream.getvalue()
            
            reader = OCRParser.get_reader()
            results = reader.readtext(image_bytes, detail=0)
            text = " ".join(results)
            return text.strip()
        except Exception as e:
            logger.error("ocr_pil_image_extraction_failed", error=str(e))
            raise e
