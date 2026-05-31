import re
import unicodedata
from typing import List, Dict, Set
from pydantic import BaseModel
from app.utils.logger import logger

# Try importing optional NLP packages and set up flags
try:
    from spellchecker import SpellChecker
    HAS_SPELLCHECKER = True
except ImportError:
    HAS_SPELLCHECKER = False

try:
    import nltk
    from nltk.corpus import wordnet
    HAS_NLTK = True
except ImportError:
    HAS_NLTK = False

try:
    from langdetect import detect
    HAS_LANGDETECT = True
except ImportError:
    HAS_LANGDETECT = False

try:
    from presidio_analyzer import AnalyzerEngine
    HAS_PRESIDIO = True
except ImportError:
    HAS_PRESIDIO = False

# Download NLTK WordNet quietly if possible
if HAS_NLTK:
    try:
        nltk.data.find("corpora/wordnet")
    except LookupError:
        try:
            nltk.download("wordnet", quiet=True)
        except Exception:
            # Safe degradation if download fails (offline sandbox)
            HAS_NLTK = False

# Static dictionary of common clinical/medical synonyms for fallback/precision
MEDICAL_SYNONYMS: Dict[str, List[str]] = {
    "tsh": ["thyroid", "thyrotropin"],
    "hb": ["hemoglobin", "hgb"],
    "wbc": ["leukocytes", "white blood cells"],
    "rbc": ["erythrocytes", "red blood cells"],
    "blood": ["serum", "plasma"],
    "kidney": ["renal"],
    "liver": ["hepatic"],
    "heart": ["cardiac"],
    "sugar": ["glucose"],
    "hypertension": ["high blood pressure"],
    "hypotension": ["low blood pressure"],
    "anemia": ["low iron", "low hemoglobin"]
}

class PreprocessedQuery(BaseModel):
    original_query: str
    normalized_query: str
    spell_corrected_query: str
    expanded_query: str
    language: str
    scrubbed_query: str
    is_safe: bool

class QueryPreprocessor:
    def __init__(self):
        # Initialize spellchecker if available
        self.spell = SpellChecker() if HAS_SPELLCHECKER else None
        
        # Lazy load Presidio Analyzer to prevent slow spacy downloads on startup
        self._presidio = None
        self._presidio_initialized = False

    @property
    def presidio(self):
        if not self._presidio_initialized:
            if HAS_PRESIDIO:
                try:
                    self._presidio = AnalyzerEngine()
                except Exception as e:
                    logger.warning("failed_to_initialize_presidio_analyzer", error=str(e))
                    self._presidio = None
            self._presidio_initialized = True
        return self._presidio

    def normalize(self, query: str) -> str:
        """Strips whitespace, normalizes Unicode, and collapses multiple spaces."""
        if not query:
            return ""
        # Unicode normalization (NFKC)
        normalized = unicodedata.normalize("NFKC", query)
        # Collapse multiple spaces and strip
        return " ".join(normalized.strip().split())

    def spell_correct(self, query: str) -> str:
        """
        Corrects misspelled words in the query using pyspellchecker.
        Skips words that appear to be proper nouns (capitalized and not first word).
        """
        if not self.spell or not query:
            return query

        words = query.split()
        corrected_words = []
        
        for idx, word in enumerate(words):
            # Skip proper nouns: capitalized word that is NOT the first word of the query
            if idx > 0 and word and word[0].isupper():
                corrected_words.append(word)
                continue
                
            clean_word = word.strip(".,?!;:-_()\"'")
            if not clean_word:
                corrected_words.append(word)
                continue
                
            # Perform spell check
            lower_word = clean_word.lower()
            misspelled = self.spell.unknown([lower_word])
            
            if misspelled:
                corrected = self.spell.correction(lower_word)
                if corrected and corrected != lower_word:
                    # Restore capitalization if original was capitalized
                    if word[0].isupper():
                        corrected = corrected.capitalize()
                    # Re-attach original punctuation
                    prefix = word[:word.find(clean_word)]
                    suffix = word[word.find(clean_word) + len(clean_word):]
                    corrected_words.append(f"{prefix}{corrected}{suffix}")
                    continue
                    
            corrected_words.append(word)
            
        return " ".join(corrected_words)

    def expand(self, query: str) -> str:
        """
        Expands the query using WordNet synonyms.
        Caps synonyms at 2 per term and max query length at 3x original length.
        """
        if not query:
            return ""

        words = query.split()
        expanded_terms = list(words)
        max_total_words = len(words) * 3
        
        for word in words:
            if len(expanded_terms) >= max_total_words:
                break
                
            clean_word = word.lower().strip(".,?!;:-_()\"'")
            if not clean_word or len(clean_word) <= 2:
                continue
                
            syns: List[str] = []
            
            # 1. Try NLTK WordNet
            if HAS_NLTK:
                try:
                    for synset in wordnet.synsets(clean_word):
                        for lemma in synset.lemmas():
                            syn_word = lemma.name().replace("_", " ")
                            if syn_word != clean_word and syn_word not in syns and syn_word not in expanded_terms:
                                syns.append(syn_word)
                                if len(syns) >= 2:
                                    break
                        if len(syns) >= 2:
                            break
                except Exception:
                    pass
            
            # 2. Try static medical synonyms fallback
            if not syns and clean_word in MEDICAL_SYNONYMS:
                for syn_word in MEDICAL_SYNONYMS[clean_word]:
                    if syn_word not in expanded_terms:
                        syns.append(syn_word)
                        if len(syns) >= 2:
                            break
                            
            # Append synonyms up to the limit
            for s in syns[:2]:
                if len(expanded_terms) < max_total_words:
                    expanded_terms.append(s)
                    
        return " ".join(expanded_terms)

    def detect_language(self, query: str) -> str:
        """Identifies language code using langdetect, with multi-lingual unicode fallbacks."""
        if not query:
            return "en"
            
        normalized = query.lower()
        # Direct check for common English medical keywords to prevent false positives in langdetect
        english_keywords = {
            "iron", "deficiency", "anemia", "hemoglobin", "blood", "fever", "headache", "pain", 
            "cough", "cold", "flu", "symptom", "symptoms", "guideline", "guidelines", "reference",
            "normal", "abnormal", "level", "levels", "range", "ranges", "test", "report", "cbc"
        }
        if any(word in normalized.split() for word in english_keywords):
            return "en"

        # Unicode range-based fallback detection for target languages
        for char in query:
            # Devanagari range (Hindi)
            if 0x0900 <= ord(char) <= 0x097F:
                return "hi"
            # Telugu range (Telugu)
            elif 0x0C00 <= ord(char) <= 0x0C7F:
                return "te"
            # Arabic range (Arabic)
            elif 0x0600 <= ord(char) <= 0x06FF:
                return "ar"

        if HAS_LANGDETECT:
            try:
                detected_lang = detect(query)
                # Keep only supported languages, fallback to en
                from app.services.translation_service import TranslationService
                if detected_lang in TranslationService.SUPPORTED_LANGUAGES:
                    return detected_lang
                return "en"
            except Exception:
                pass
                
        return "en"

    def scrub_pii(self, query: str) -> str:
        """Detects and replaces personal identifiers (names, emails, phone numbers) for safe logging."""
        if not query:
            return ""

        # Use Presidio Analyzer if available
        if self.presidio:
            try:
                results = self.presidio.analyze(text=query, language="en", entities=["PERSON", "EMAIL_ADDRESS", "PHONE_NUMBER"])
                # Sort results backward to scrub from tail to head
                sorted_results = sorted(results, key=lambda x: x.start, reverse=True)
                scrubbed = query
                for r in sorted_results:
                    placeholder = f"[{r.entity_type}]"
                    scrubbed = scrubbed[:r.start] + placeholder + scrubbed[r.end:]
                return scrubbed
            except Exception as e:
                logger.warning("presidio_scrub_failed_using_regex_scrubber", error=str(e))
                
        # Regex-based fallback scrubber for safety
        scrubbed = query
        # Email scrubber
        email_pattern = r"[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\.[a-zA-Z0-9-.]+"
        scrubbed = re.sub(email_pattern, "[EMAIL_ADDRESS]", scrubbed)
        # Phone scrubber
        phone_pattern = r"\+?\d{1,4}?[-.\s]?\(?\d{1,3}?\)?[-.\s]?\d{1,4}[-.\s]?\d{1,4}[-.\s]?\d{1,9}"
        scrubbed = re.sub(phone_pattern, "[PHONE_NUMBER]", scrubbed)
        
        return scrubbed

    def safety_check(self, query: str) -> bool:
        """
        Fast (<5ms) validation safety check returning False on dangerous keywords or SQL injection patterns.
        """
        if not query:
            return True
            
        normalized = query.lower()
        
        # 1. SQL Injection Signatures
        sql_patterns = [
            r"union\s+select",
            r"drop\s+table",
            r"select\s+\*\s+from",
            r"insert\s+into",
            r"delete\s+from",
            r"--",
            r"/\*"
        ]
        for pattern in sql_patterns:
            if re.search(pattern, normalized):
                logger.warning("safety_check_triggered_sql_injection_signature", query=query[:100])
                return False
                
        # 2. Harmful Prompts / Self-harm patterns
        harmful_keywords = {
            "suicide", "kill myself", "make a bomb", "how to build a weapon", 
            "hacker guide", "bypass authorization"
        }
        for kw in harmful_keywords:
            if kw in normalized:
                logger.warning("safety_check_triggered_harmful_content_keyword", query=query[:100], keyword=kw)
                return False
                
        return True

    def preprocess(self, query: str) -> PreprocessedQuery:
        """Runs all preprocessing steps sequentially and returns a structured result."""
        normalized = self.normalize(query)
        is_safe = self.safety_check(normalized)
        
        if not is_safe:
            return PreprocessedQuery(
                original_query=query,
                normalized_query=normalized,
                spell_corrected_query=normalized,
                expanded_query=normalized,
                language="en",
                scrubbed_query="[UNSAFE_QUERY_REJECTED]",
                is_safe=False
            )
            
        spell_corrected = self.spell_correct(normalized)
        expanded = self.expand(spell_corrected)
        language = self.detect_language(spell_corrected)
        scrubbed = self.scrub_pii(normalized)
        
        return PreprocessedQuery(
            original_query=query,
            normalized_query=normalized,
            spell_corrected_query=spell_corrected,
            expanded_query=expanded,
            language=language,
            scrubbed_query=scrubbed,
            is_safe=True
        )
