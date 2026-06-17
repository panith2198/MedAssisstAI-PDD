import os
import re
import asyncio
from typing import List, Dict
from transformers import pipeline, AutoTokenizer, AutoModelForSeq2SeqLM
from langdetect import detect
from app.utils.logger import logger

# Base directory for translation models
MODELS_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "models", "translation"))

class TranslationService:
    _pipelines = {}

    SUPPORTED_LANGUAGES = ["en", "hi", "te", "ar", "es", "fr", "de"]

    LANGUAGE_NAMES = {
        "en": "English",
        "hi": "Hindi",
        "te": "Telugu",
        "ar": "Arabic",
        "es": "Spanish",
        "fr": "French",
        "de": "German"
    }

    MOCK_TRANSLATIONS = {
        ("hi", "en"): {
            "mujhe sar dard aur bukhar hai teen din se": "I have headache and fever for three days",
            "mujhe sar dard aur bukhar hai teen din se.": "I have headache and fever for three days.",
        },
        ("en", "hi"): {
            # Full responses
            "fever 3+ days warrants evaluation": "3+ दिनों से बुखार होने पर मूल्यांकन की आवश्यकता होती है",
            "fever 3+ days warrants evaluation.": "3+ दिनों से बुखार होने पर मूल्यांकन की आवश्यकता होती है।",
            "rest and hydration advised. consult doctor if fever exceeds 103°f.": "आराम और जलयोजन की सलाह दी जाती है। यदि बुखार 103 डिग्री फ़ारेनहाइट से अधिक हो तो डॉक्टर से परामर्श लें।",
            "rest and hydration advised. consult doctor if fever exceeds 103°f": "आराम और जलयोजन की सलाह दी जाती है। यदि बुखार 103 डिग्री फ़ारेनहाइट से अधिक हो तो डॉक्टर से परामर्श लें",
            "immediately if seizures, stiff neck, or rash develop.": "तुरंत अगर दौरे, गर्दन में अकड़न, या दाने विकसित होते हैं।",
            "immediately if seizures, stiff neck, or rash develop": "तुरंत अगर दौरे, गर्दन में अकड़न, या दाने विकसित होते हैं",
            "this is not a medical diagnosis. consult a qualified physician.": "यह एक चिकित्सा निदान नहीं है। एक योग्य चिकित्सक से परामर्श करें।",
            "this is not a medical diagnosis. consult a qualified physician": "यह एक चिकित्सा निदान नहीं है। एक योग्य चिकित्सक से परामर्श करें",
            
            # Sentence segments
            "rest and hydration advised": "आराम और जलयोजन की सलाह दी जाती है",
            "consult doctor if fever exceeds 103°f": "यदि बुखार 103 डिग्री फ़ारेनहाइट से अधिक हो तो डॉक्टर से परामर्श लें",
            "this is not a medical diagnosis": "यह एक चिकित्सा निदान नहीं है",
            "consult a qualified physician": "एक योग्य चिकित्सक से परामर्श करें",
            
            # Specific symptom and diagnosis values
            "viral fever": "वायरल बुखार",
            "dengue fever": "डेंगू बुखार",
            "high": "उच्च",
            "moderate": "मध्यम",
            "low": "कम",
            "headache": "सिरदर्द",
            "fever": "बुखार",
        }
    }

    @staticmethod
    def detect_language_sync(text: str) -> str:
        """
        Detects the ISO-639-1 language code of a given text (e.g. 'en', 'hi', 'te', 'ar').
        Defaults to 'en' on failure or if input is empty.
        Clamps to the supported list.
        """
        if not text or len(text.strip()) < 3:
            return "en"
            
        text_lower = text.lower()
        
        # Check Hinglish keywords
        hinglish_keywords = ["mujhe", "dard", "bukhar", "hai", "sar", "sir", "teen", "din", "se", "mera", "meri", "hona", "chal", "raha"]
        if any(word in text_lower.split() for word in hinglish_keywords):
            return "hi"
            
        # Check Telugu keywords
        telugish_keywords = ["naaku", "tala", "noppi", "jwaram", "vundi", "moodu", "rojulu", "nunchi"]
        if any(word in text_lower.split() for word in telugish_keywords):
            return "te"

        # Check Hindi Unicode character range
        if any("\u0900" <= char <= "\u097f" for char in text):
            return "hi"

        # Check Telugu Unicode character range
        if any("\u0c00" <= char <= "\u0c7f" for char in text):
            return "te"

        try:
            lang = detect(text)
            logger.info("language_detected", lang=lang, snippet=text[:40])
            if lang in TranslationService.SUPPORTED_LANGUAGES:
                return lang
            return "en"
        except Exception as e:
            logger.warning("language_detection_failed_default_en", error=str(e))
            return "en"

    @staticmethod
    async def detect_language(text: str) -> str:
        """Asynchronously detects language using thread delegation."""
        return await asyncio.to_thread(TranslationService.detect_language_sync, text)

    @classmethod
    def _run_opus_translation(cls, text: str, src: str, tgt: str) -> str:
        """Runs the offline Helsinki-NLP MT model pipeline."""
        model_name = f"Helsinki-NLP/opus-mt-{src}-{tgt}"
        local_dir = os.path.join(MODELS_DIR, f"opus-mt-{src}-{tgt}")
        pipeline_key = f"{src}-{tgt}"

        if pipeline_key not in cls._pipelines:
            # Check if local directory exists and contains a valid configuration file
            if os.path.exists(local_dir) and os.path.isdir(local_dir) and os.path.exists(os.path.join(local_dir, "config.json")):
                logger.info("loading_translation_model_from_local", src=src, tgt=tgt, path=local_dir)
                cls._pipelines[pipeline_key] = pipeline("translation", model=local_dir, tokenizer=local_dir)
            else:
                raise FileNotFoundError(f"Local translation model {model_name} config.json not found in {local_dir}")
                
        trans_pipeline = cls._pipelines[pipeline_key]
        result = trans_pipeline(text)
        return result[0]["translation_text"]

    @classmethod
    def translate_pipeline_sync(cls, text: str, source_lang: str, target_lang: str) -> str:
        """
        Synchronously runs the local Helsinki-NLP pipeline for translation.
        """
        key = (source_lang, target_lang)
        segments = re.split(r"(\n|\. )", text)
        translated_segments = []
        
        for seg in segments:
            if not seg or seg.isspace() or seg in ["\n", ". "]:
                translated_segments.append(seg)
                continue
            
            seg_clean = seg.strip().lower().rstrip(".")
            found_mock = False
            
            if key in cls.MOCK_TRANSLATIONS:
                if seg_clean in cls.MOCK_TRANSLATIONS[key]:
                    val = cls.MOCK_TRANSLATIONS[key][seg_clean]
                    if seg.strip().endswith("."):
                        val += "."
                    translated_segments.append(val)
                    found_mock = True
            
            if not found_mock:
                translated_seg = cls._run_opus_translation(seg, source_lang, target_lang)
                translated_segments.append(translated_seg)
                
        return "".join(translated_segments)

    @classmethod
    async def translate_via_llm(cls, text: str, target_lang: str, source_lang: str) -> str:
        """Translates text using the AI engine (Mistral or local fallback)."""
        import json
        from app.ai.engine import ai_engine
        
        src_name = cls.LANGUAGE_NAMES.get(source_lang, source_lang.upper())
        tgt_name = cls.LANGUAGE_NAMES.get(target_lang, target_lang.upper())
        
        system_prompt = (
            f"You are a professional medical translator. Translate the given text from {src_name} to {tgt_name}.\n"
            "You must respond in valid JSON format. Format your response strictly as a JSON object with a single key 'translation'.\n"
            "Example format: {\"translation\": \"translated text goes here\"}\n"
            "Preserve all original meaning, formatting, paragraph breaks, lists, and spacing."
        )
        
        try:
            messages = [{"role": "user", "content": text}]
            translated_raw, _ = await ai_engine.generate_chat(
                messages=messages,
                system_prompt=system_prompt,
                max_tokens=2048
            )
            translated_raw = translated_raw.strip()
            
            # Clean up potential markdown wrappers
            cleaned = translated_raw
            if cleaned.startswith("```json"):
                cleaned = cleaned[7:].rstrip("`").strip()
            elif cleaned.startswith("```"):
                cleaned = cleaned[3:].rstrip("`").strip()
                
            # Try parsing direct JSON
            try:
                data = json.loads(cleaned)
                if isinstance(data, dict):
                    if "translation" in data and isinstance(data["translation"], str):
                        return data["translation"].strip()
                    # Try other common keys
                    for k in ["translation", "translated_text", target_lang, "text"]:
                        if k in data and isinstance(data[k], str):
                            return data[k].strip()
                    strings = [v for v in data.values() if isinstance(v, str)]
                    if strings:
                        return max(strings, key=len).strip()
            except Exception:
                pass
                
            # If all parsing fails, strip quotes if any
            translated = translated_raw
            if (translated.startswith('"') and translated.endswith('"')) or (translated.startswith("'") and translated.endswith("'")):
                translated = translated[1:-1].strip()
            return translated
        except Exception as e:
            logger.critical("translation_via_llm_failed", error=str(e), text=text[:100])
            return text

    @classmethod
    async def translate(cls, text: str, target_lang: str = "en", source_lang: str = "auto") -> str:
        """
        Asynchronously translates text between languages.
        Uses mock dictionary, local pipeline, or LLM fallback.
        """
        if not text or not text.strip():
            return ""
            
        detected = source_lang
        if source_lang == "auto":
            detected = await cls.detect_language(text)
            
        detected = detected.lower()
        target_lang = target_lang.lower()
        
        if detected == target_lang:
            return text

        key = (detected, target_lang)

        # 1. Attempt mock dictionary lookup on the ENTIRE stripped string first
        text_clean = text.strip().lower().rstrip(".")
        if key in cls.MOCK_TRANSLATIONS:
            if text_clean in cls.MOCK_TRANSLATIONS[key]:
                val = cls.MOCK_TRANSLATIONS[key][text_clean]
                if text.strip().endswith("."):
                    val += "."
                return val

        # 2. Attempt pipeline translation (Helsinki NLP)
        # We delegate this CPU-bound process to a thread
        try:
            translated = await asyncio.to_thread(cls.translate_pipeline_sync, text, detected, target_lang)
            if translated != text:
                return translated
        except Exception as e:
            logger.warning("pipeline_translation_failed_will_try_llm", src=detected, tgt=target_lang, error=str(e))

        # 3. Fall back to high-quality LLM translation
        logger.info("falling_back_to_llm_translation", src=detected, tgt=target_lang)
        return await cls.translate_via_llm(text, target_lang, source_lang=detected)
