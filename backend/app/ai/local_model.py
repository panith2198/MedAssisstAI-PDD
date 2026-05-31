import os
import asyncio
from typing import Optional
from llama_cpp import Llama
from app.config import settings
from app.utils.logger import logger

class LocalModel:
    def __init__(self, model_path: Optional[str] = None):
        self.model_path = model_path or settings.LOCAL_MODEL_PATH
        self.llm = None
        
        # Load the local model only if the path is configured and the file exists.
        # This prevents application startup failures if the local weights are not pre-downloaded.
        if self.model_path and os.path.exists(self.model_path):
            try:
                # Initialize Llama-cpp engine with standard CPU resource settings
                self.llm = Llama(
                    model_path=self.model_path,
                    n_ctx=2048,
                    n_threads=4,
                    verbose=False
                )
                logger.info("local_model_loaded_successfully", model_path=self.model_path)
            except Exception as e:
                logger.error("local_model_load_failed", model_path=self.model_path, error=str(e))
        else:
            logger.warning("local_model_disabled_or_not_found", model_path=self.model_path)

    def _sync_generate(self, prompt: str, max_tokens: int = 512) -> str:
        """Synchronous CPU inference function run in executor thread."""
        if not self.llm:
            raise ValueError("Local GGUF model is not loaded or configured.")
        
        response = self.llm(
            prompt,
            max_tokens=max_tokens,
            temperature=0.1
        )
        return response["choices"][0]["text"].strip()

    async def generate(self, prompt: str, max_tokens: int = 512) -> str:
        """
        Runs GGUF inference in a separate thread pool to ensure the FastAPI 
        async event loop remains non-blocking and responsive.
        """
        if not self.llm:
            raise ValueError("Local GGUF model is not loaded or configured.")
            
        try:
            return await asyncio.to_thread(self._sync_generate, prompt, max_tokens)
        except Exception as e:
            logger.error("local_model_inference_failed", error=str(e))
            raise e
