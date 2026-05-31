from typing import Optional, List, Dict, Any
from mistralai.client import Mistral
from app.config import settings
from app.utils.logger import logger

class MistralClient:
    def __init__(self, api_key: Optional[str] = None):
        self.api_key = api_key or settings.MISTRAL_API_KEY
        self.model = settings.MISTRAL_MODEL
        self._clients_cache = {}

    @property
    def client(self) -> Optional[Mistral]:
        if not self.api_key:
            return None
        import asyncio
        try:
            loop = asyncio.get_running_loop()
        except RuntimeError:
            loop = None
        
        if loop not in self._clients_cache:
            self._clients_cache[loop] = Mistral(api_key=self.api_key)
        return self._clients_cache[loop]

    async def complete(self, messages: List[Dict[str, Any]], max_tokens: int = 1024) -> str:
        """
        Executes an asynchronous chat completion call using Mistral AI.
        Forces JSON output format and uses a low temperature (0.1) for consistent medical output.
        """
        if not self.client:
            raise ValueError("Mistral API key is not configured.")
        
        try:
            response = await self.client.chat.complete_async(
                model=self.model,
                messages=messages,
                max_tokens=max_tokens,
                temperature=0.1,
                response_format={'type': 'json_object'}
            )
            return response.choices[0].message.content
        except Exception as e:
            logger.error("mistral_chat_completion_error", error=str(e), model=self.model)
            raise e
