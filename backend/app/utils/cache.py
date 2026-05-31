from typing import Optional
import redis.asyncio as redis
from app.config import settings
from app.utils.logger import logger

class RedisCache:
    def __init__(self):
        self._clients_cache = {}

    @property
    def redis_client(self):
        import asyncio
        try:
            loop = asyncio.get_running_loop()
        except RuntimeError:
            loop = None
        
        if loop not in self._clients_cache:
            self._clients_cache[loop] = redis.from_url(settings.REDIS_URL, decode_responses=True)
        return self._clients_cache[loop]

    async def get(self, key: str) -> Optional[str]:
        """Retrieve key value from cache."""
        try:
            return await self.redis_client.get(key)
        except Exception as e:
            logger.error("redis_get_error", key=key, error=str(e))
            return None

    async def set(self, key: str, value: str, expire: Optional[int] = None) -> bool:
        """Set key value in cache with optional TTL expiration (seconds)."""
        try:
            await self.redis_client.set(key, value, ex=expire)
            return True
        except Exception as e:
            logger.error("redis_set_error", key=key, error=str(e))
            return False

    async def delete(self, key: str) -> bool:
        """Remove key from cache."""
        try:
            await self.redis_client.delete(key)
            return True
        except Exception as e:
            logger.error("redis_delete_error", key=key, error=str(e))
            return False

    async def exists(self, key: str) -> bool:
        """Check if key exists in cache."""
        try:
            val = await self.redis_client.exists(key)
            return val > 0
        except Exception as e:
            logger.error("redis_exists_error", key=key, error=str(e))
            return False

    async def is_blacklisted(self, jti: str) -> bool:
        """Check if a JWT ID (jti) is blacklisted."""
        try:
            return await self.exists(f"blacklist:{jti}")
        except Exception as e:
            logger.error("redis_blacklist_check_error", jti=jti, error=str(e))
            return False

    async def blacklist_token(self, jti: str, expire_seconds: int) -> bool:
        """Blacklist a JWT ID (jti) for a specified expiration time (seconds)."""
        try:
            return await self.set(f"blacklist:{jti}", "1", expire=expire_seconds)
        except Exception as e:
            logger.error("redis_blacklist_error", jti=jti, error=str(e))
            return False

cache = RedisCache()
