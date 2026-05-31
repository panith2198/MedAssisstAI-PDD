import re
from typing import List, Dict, Any, Optional
from decimal import Decimal
from app.utils.logger import logger

# Try loading spaCy for clinical entity and quantity detection
try:
    import spacy
    try:
        nlp = spacy.load("en_core_web_sm")
        HAS_SPACY = True
        logger.info("spacy_ner_extractor_initialized_successfully")
    except Exception as model_err:
        HAS_SPACY = False
        logger.warning("spacy_model_not_found_degrading_to_regex", error=str(model_err))
except ImportError:
    HAS_SPACY = False
    logger.info("spacy_not_installed_degrading_to_regex")

# Defined database of standard reference ranges and units in case the report doesn't print them
BIOMARKER_RULES = {
    "Hemoglobin (Hb)": {
        "pattern": r"\b(hb|hemoglobin|haemoglobin)\b",
        "default_unit": "g/dL",
        "ref_low": Decimal("12.0"),
        "ref_high": Decimal("17.5"),
    },
    "White Blood Cell (WBC)": {
        "pattern": r"\b(wbc|white blood cell( count)?)\b",
        "default_unit": "10^9/L",
        "ref_low": Decimal("4.0"),
        "ref_high": Decimal("11.0"),
    },
    "Red Blood Cell (RBC)": {
        "pattern": r"\b(rbc|red blood cell( count)?)\b",
        "default_unit": "10^12/L",
        "ref_low": Decimal("4.3"),
        "ref_high": Decimal("5.9"),
    },
    "Platelets": {
        "pattern": r"\b(platelet( count)?|plt)\b",
        "default_unit": "10^3/uL",
        "ref_low": Decimal("150"),
        "ref_high": Decimal("450"),
    },
    "Glucose": {
        "pattern": r"\b(glucose|fasting blood sugar|fbs)\b",
        "default_unit": "mg/dL",
        "ref_low": Decimal("70"),
        "ref_high": Decimal("100"),
    },
    "Creatinine": {
        "pattern": r"\b(creatinine|creat|scr)\b",
        "default_unit": "mg/dL",
        "ref_low": Decimal("0.6"),
        "ref_high": Decimal("1.3"),
    },
    "Cholesterol": {
        "pattern": r"\b(cholesterol|chol)\b",
        "default_unit": "mg/dL",
        "ref_low": Decimal("100"),
        "ref_high": Decimal("200"),
    },
    "Thyroid Stimulating Hormone (TSH)": {
        "pattern": r"\b(tsh|thyroid stimulating hormone)\b",
        "default_unit": "uIU/mL",
        "ref_low": Decimal("0.4"),
        "ref_high": Decimal("4.5"),
    }
}

class BiomarkerExtractor:
    @staticmethod
    def extract(text: str) -> List[Dict[str, Any]]:
        """
        Parses text input (e.g., extracted OCR/PDF text) to extract biomarker values, units, 
        and reference ranges. Calculates status ('normal', 'low', 'high', 'critical') and flag.
        Optionally uses spaCy NER to find numbers and measurements when available.
        """
        results = []
        lines = [line.strip() for line in text.split("\n") if line.strip()]
        
        # Optionally preprocess with spaCy if loaded
        spacy_quantities = {}
        if HAS_SPACY:
            try:
                doc = nlp(text)
                # Find QUANTITY or CARDINAL entities to cross-reference with values
                for ent in doc.ents:
                    if ent.label_ in ("QUANTITY", "CARDINAL"):
                        # Save entity text mapping for fuzzy match support
                        spacy_quantities[ent.text.strip()] = ent.label_
            except Exception as e:
                logger.warning("spacy_ner_processing_failed", error=str(e))

        for name, rules in BIOMARKER_RULES.items():
            pattern = re.compile(rules["pattern"], re.IGNORECASE)
            
            for line in lines:
                match = pattern.search(line)
                if not match:
                    continue
                
                # Extract value, unit, and range after the matched label
                start_index = match.end()
                sub_text = line[start_index:]
                
                # Regex matches values, optional units, and optional reference intervals:
                # Group 1: Value
                # Group 2: Unit
                # Group 3/4: Range low/high
                # Group 5: < High limit
                # Group 6: > Low limit
                value_pattern = re.compile(
                    r"[\s\.:]*(\d+(?:\.\d+)?)"                       # Value
                    r"\s*([a-zA-Z0-9^/μ\u03BC]+)?"                   # Optional Unit
                    r"\s*(?:.*?(\d+(?:\.\d+)?)\s*-\s*(\d+(?:\.\d+)?)"# Range Low-High
                    r"|.*?(?:<\s*(\d+(?:\.\d+)?))"                   # OR < High
                    r"|.*?(?:>\s*(\d+(?:\.\d+)?)))?",                # OR > Low
                    re.IGNORECASE
                )
                
                val_match = value_pattern.search(sub_text)
                if val_match:
                    try:
                        val_str = val_match.group(1)
                        value = Decimal(val_str)
                        
                        # Extract Unit or fallback
                        unit_raw = val_match.group(2)
                        unit = unit_raw.strip() if unit_raw else rules["default_unit"]
                        
                        # Reference Range parsing
                        ref_low = rules["ref_low"]
                        ref_high = rules["ref_high"]
                        
                        if val_match.group(3) and val_match.group(4):
                            ref_low = Decimal(val_match.group(3))
                            ref_high = Decimal(val_match.group(4))
                        elif val_match.group(5):
                            ref_low = Decimal("0")
                            ref_high = Decimal(val_match.group(5))
                        elif val_match.group(6):
                            ref_low = Decimal(val_match.group(6))
                            ref_high = Decimal("999999")
                            
                        # Evaluate health status and flag
                        status = "normal"
                        flag = None
                        
                        if value < ref_low:
                            status = "low"
                            flag = "L"
                            # Critical Low check (less than 70% of lower boundary)
                            if value < ref_low * Decimal("0.7"):
                                status = "critical"
                        elif value > ref_high:
                            status = "high"
                            flag = "H"
                            # Critical High check (greater than 130% of upper boundary)
                            if value > ref_high * Decimal("1.3"):
                                status = "critical"
                                
                        results.append({
                            "name": name,
                            "value": float(value),
                            "unit": unit,
                            "reference_low": float(ref_low) if ref_low != Decimal("0") else None,
                            "reference_high": float(ref_high) if ref_high != Decimal("999999") else None,
                            "status": status,
                            "flag": flag
                        })
                        # Once matched and parsed for this specific biomarker, stop looking in other lines
                        break
                        
                    except Exception as parse_err:
                        logger.warning("biomarker_regex_extraction_failed", line=line, error=str(parse_err))
                        
        return results
