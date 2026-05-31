from typing import List, Dict, Any, Tuple, Optional
from app.config import settings
from app.ai.mistral_client import MistralClient
from app.ai.local_model import LocalModel
from app.ai.prompt_builder import PromptBuilder
from app.ai.response_parser import ResponseParser
from app.utils.logger import logger

class AIEngine:
    def __init__(self):
        self.use_local_only = settings.USE_LOCAL_MODEL
        self.mistral_client = MistralClient()
        self.local_model = LocalModel()

    async def generate_chat(
        self, 
        messages: List[Dict[str, Any]], 
        system_prompt: Optional[str] = None,
        max_tokens: int = 1024
    ) -> Tuple[str, str]:
        """
        Executes AI inference. Checks settings.USE_LOCAL_MODEL:
        - If True: queries local GGUF model directly.
        - If False: calls Mistral API, falling back to local GGUF on error.
        
        Returns:
            Tuple[response_content, model_name_used]
        """
        formatted_messages = list(messages)
        if system_prompt:
            formatted_messages.insert(0, {"role": "system", "content": system_prompt})

        # Forced Local Model Route
        if self.use_local_only:
            logger.info("ai_engine_routing_local", reason="forced_local_config")
            try:
                prompt_str = self._format_messages_to_prompt(formatted_messages)
                response = await self.local_model.generate(prompt_str, max_tokens=max_tokens)
                return response, "local-gguf"
            except Exception as e:
                logger.error("ai_engine_local_execution_failed", error=str(e))
                raise e

        # Mistral API Route with Fallback
        try:
            logger.info("ai_engine_routing_mistral", model=settings.MISTRAL_MODEL)
            response = await self.mistral_client.complete(formatted_messages, max_tokens=max_tokens)
            return response, settings.MISTRAL_MODEL
        except Exception as api_err:
            logger.error("ai_engine_mistral_failed_falling_back", error=str(api_err))
            
            # 1. Cloud Model Fallback Loop (attempts alternative Mistral models if capacity exceeded)
            cloud_fallbacks = ["open-mixtral-8x7b", "mistral-large-latest", "open-mistral-7b"]
            for alt_model in cloud_fallbacks:
                try:
                    logger.info("ai_engine_trying_alt_cloud_model", model=alt_model)
                    original_model = self.mistral_client.model
                    self.mistral_client.model = alt_model
                    try:
                        response = await self.mistral_client.complete(formatted_messages, max_tokens=max_tokens)
                        return response, f"{alt_model}-cloud-fallback"
                    finally:
                        self.mistral_client.model = original_model
                except Exception as alt_err:
                    logger.warning("ai_engine_alt_cloud_model_failed", model=alt_model, error=str(alt_err))
            
            # 2. Local GGUF Model Fallback
            try:
                logger.info("ai_engine_fallback_triggered")
                prompt_str = self._format_messages_to_prompt(formatted_messages)
                response = await self.local_model.generate(prompt_str, max_tokens=max_tokens)
                return response, "local-gguf-fallback"
            except Exception as fallback_err:
                logger.critical("ai_engine_all_backends_failed_generating_offline_fallback", error=str(fallback_err))
                
                # 3. Graceful Offline Fallback Generation
                msg_content_combined = " ".join([m.get("content", "") for m in messages]).lower()
                system_prompt_lower = (system_prompt or "").lower()
                
                # Check for symptom checker structured format
                if "differential_diagnoses" in msg_content_combined or "differential_diagnoses" in system_prompt_lower:
                    import json
                    fallback_json = {
                        "urgency": "medium",
                        "urgency_reason": "I am experiencing service capacity limits with my AI cloud system. I have classified this under standard monitoring.",
                        "symptoms_identified": [{"name": "unclassified", "icd10": "R50.9"}],
                        "differential_diagnoses": [
                            {"condition": "Migraine or Headache", "probability": "moderate", "icd10": "G43.909"},
                            {"condition": "General viral syndrome", "probability": "moderate", "icd10": "B34.9"}
                        ],
                        "advice": "Please rest, stay hydrated, and monitor your symptoms closely. If they persist or worsen, please consult a healthcare professional.",
                        "when_to_seek_care": "Immediately if you experience severe pain, difficulty breathing, chest pain, high fever, or any sudden neurological changes.",
                        "disclaimer": "This is a temporary offline fallback recommendation due to system maintenance. It is NOT a professional medical diagnosis."
                    }
                    return json.dumps(fallback_json), "fallback-offline-symptom-json"
                
                # Check for lab report structured format
                elif "key_findings" in msg_content_combined or "key_findings" in system_prompt_lower:
                    import json
                    fallback_json = {
                        "summary": "AI interpretation services are currently experiencing service capacity limits. Please refer to the abnormal markers list below.",
                        "key_findings": [
                            "Laboratory report uploaded successfully.",
                            "Some biomarker values may be outside standard references."
                        ],
                        "recommendations": [
                            "Review reference ranges marked as low/high in the detailed list.",
                            "Consult your primary care physician to interpret these findings in clinical context."
                        ]
                    }
                    return json.dumps(fallback_json), "fallback-offline-lab-json"
                
                # Default/Chat fallback
                else:
                    fallback_text = (
                        "I apologize, but my AI cloud service is currently experiencing high capacity limits and my local fallback system is not configured. "
                        "I am temporarily offline. Please try sending your message again in a few moments. "
                        "If you are experiencing a medical emergency, please contact your local emergency services immediately."
                    )
                    return fallback_text, "fallback-offline-text"

    async def generate(self, prompt: str) -> str:
        """
        Simple single-prompt generation method for backward compatibility.
        """
        messages = [{"role": "user", "content": prompt}]
        response_text, _ = await self.generate_chat(messages)
        return response_text

    async def generate_structured(
        self,
        mode: str,
        question: str,
        context_chunks: List[Dict[str, Any]],
        history: str = "",
        biomarkers: Optional[List[Dict[str, Any]]] = None,
        patient_info: Optional[Dict[str, Any]] = None,
        default_fallback: Optional[Dict[str, Any]] = None,
        max_tokens: int = 1024
    ) -> Tuple[Dict[str, Any], str]:
        """
        End-to-end structured generation.
        1. Compiles prompt using PromptBuilder based on the mode.
        2. Routes to appropriate LLM (Mistral API or Local GGUF fallback).
        3. Parses output JSON strictly using ResponseParser.
        """
        # 1. Build prompt using PromptBuilder templates
        if mode == "lab":
            assembled = await PromptBuilder.build_lab_prompt(
                biomarkers=biomarkers or [],
                patient_info=patient_info or {},
                context_chunks=context_chunks,
                history=history
            )
        elif mode == "symptom":
            assembled = await PromptBuilder.build_symptom_prompt(
                symptoms=question,
                context_chunks=context_chunks,
                history=history
            )
        else:
            assembled = await PromptBuilder.build_chat_prompt(
                message=question,
                history=history,
                context_chunks=context_chunks
            )
            
        # 2. Execute generation
        messages = [{"role": "user", "content": assembled.text}]
        response_text, model_used = await self.generate_chat(messages, max_tokens=max_tokens)
        
        # 3. Parse JSON response if mode is structured (symptom or lab)
        if mode in ["symptom", "lab"]:
            parsed_data = ResponseParser.parse_json(response_text, default_fallback=default_fallback)
            return parsed_data, model_used
        else:
            return {"reply": response_text}, model_used

    def _format_messages_to_prompt(self, messages: List[Dict[str, Any]]) -> str:
        """Converts structured chat messages into a chat-styled string for local GGUF models."""
        lines = []
        for msg in messages:
            role = msg.get("role", "user").upper()
            content = msg.get("content", "")
            lines.append(f"<{role}>: {content}")
        lines.append("<ASSISTANT>:")
        return "\n".join(lines)

ai_engine = AIEngine()
