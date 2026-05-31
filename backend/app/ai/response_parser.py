import re
import json
from typing import Dict, Any, Optional
from app.utils.logger import logger

class ResponseParser:
    @staticmethod
    def extract_json_string(text: str) -> str:
        """
        Locates and extracts the JSON substring from raw text.
        Removes markdown wrappers (e.g. ```json ... ```).
        """
        cleaned = text.strip()
        
        # Strip markdown code block markers
        cleaned = re.sub(r"^```(?:json|yaml|yml)?\s*", "", cleaned, flags=re.IGNORECASE)
        cleaned = re.sub(r"\s*```$", "", cleaned)
        cleaned = cleaned.strip()
        
        # Find first '{' and last '}'
        first_brace = cleaned.find("{")
        last_brace = cleaned.rfind("}")
        
        if first_brace != -1 and last_brace != -1 and last_brace > first_brace:
            return cleaned[first_brace:last_brace + 1]
            
        return cleaned

    @staticmethod
    def clean_json_string(json_str: str) -> str:
        """
        Cleans common JSON malformations such as trailing commas or control characters.
        """
        # Remove trailing commas inside objects/arrays before closing characters
        json_str = re.sub(r",\s*([\]}])", r"\1", json_str)
        # Remove raw control characters (except standard whitespace codes)
        json_str = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f-\x9f]", "", json_str)
        return json_str

    @classmethod
    def parse_json(cls, text: str, default_fallback: Optional[Dict[str, Any]] = None) -> Dict[str, Any]:
        """
        Parses JSON out of raw text, applying sanitization and fallback logic.
        """
        if not text or not text.strip():
            if default_fallback is not None:
                return default_fallback
            raise ValueError("Empty input string cannot be parsed as JSON.")

        json_str = cls.extract_json_string(text)
        json_str = cls.clean_json_string(json_str)
        
        try:
            return json.loads(json_str)
        except json.JSONDecodeError as err:
            logger.error("response_parser_json_decode_failed", raw_text=text[:200], error=str(err))
            
            if default_fallback is not None:
                return default_fallback
            raise err
