import asyncio
from typing import List
from app.rag.sentence_transformer import SentenceTransformerEmbedder

class Embedder:
    _embedder_instance = None

    @classmethod
    def _get_instance(cls) -> SentenceTransformerEmbedder:
        if cls._embedder_instance is None:
            cls._embedder_instance = SentenceTransformerEmbedder()
        return cls._embedder_instance

    @classmethod
    def get_embedding(cls, text: str) -> List[float]:
        """
        Synchronously compute embedding vector (384 dimensions) for a given text.
        Returns a list of float values.
        """
        instance = cls._get_instance()
        embedding = instance.embed_query(text)
        return embedding.tolist()

    @classmethod
    async def get_embedding_async(cls, text: str) -> List[float]:
        """
        Asynchronously compute embedding vector in a separate thread pool.
        """
        return await asyncio.to_thread(cls.get_embedding, text)
