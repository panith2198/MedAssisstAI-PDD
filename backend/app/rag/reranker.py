import os
import asyncio
from typing import List, Any, Tuple
import numpy as np
from app.utils.logger import logger
from app.rag.sentence_transformer import SentenceTransformerEmbedder

# Conditional import to support systems without sentence-transformers CrossEncoder support
try:
    from sentence_transformers import CrossEncoder
    HAS_CROSS_ENCODER = True
except ImportError:
    HAS_CROSS_ENCODER = False

class Reranker:
    def __init__(self, model_name: str = "cross-encoder/ms-marco-MiniLM-L-6-v2", cache_dir: str = "models_cache"):
        self.model_name = model_name
        self.model = None
        
        base_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
        self.cache_dir = os.path.join(base_dir, cache_dir)
        
        # Instantiate bi-encoder as fallback
        self.fallback_embedder = SentenceTransformerEmbedder()
        
        if HAS_CROSS_ENCODER:
            self._load_model()
        else:
            logger.warning("cross_encoder_package_missing_using_bi_encoder_fallback")

    def _load_model(self):
        try:
            logger.info("loading_cross_encoder_model", model_name=self.model_name, cache_dir=self.cache_dir)
            # Try offline loading first to avoid network checks/errors
            self.model = CrossEncoder(self.model_name, cache_folder=self.cache_dir, local_files_only=True)
            logger.info("cross_encoder_model_loaded_offline_successfully")
        except Exception as offline_err:
            logger.info("cross_encoder_offline_load_failed_trying_online_fetch", error=str(offline_err))
            try:
                self.model = CrossEncoder(self.model_name, cache_folder=self.cache_dir, local_files_only=False)
                logger.info("cross_encoder_model_loaded_successfully")
            except Exception as e:
                logger.warning("cross_encoder_failed_to_load_falling_back_to_bi_encoder", error=str(e))
                self.model = None

    def _truncate_text(self, text: str, max_tokens: int = 512) -> str:
        """Truncates text to a token limit to prevent silent truncation errors."""
        if not text:
            return ""
            
        # Attempt truncation using Hugging Face tokenizer if loaded
        if self.model and hasattr(self.model, "tokenizer") and self.model.tokenizer:
            try:
                tokens = self.model.tokenizer.encode(
                    text, 
                    add_special_tokens=False, 
                    max_length=max_tokens, 
                    truncation=True
                )
                return self.model.tokenizer.decode(tokens)
            except Exception as e:
                logger.warning("cross_encoder_tokenizer_truncation_failed", error=str(e))
                
        # Fallback word-level approximation (0.75 words per token average)
        words = text.split()
        word_limit = int(max_tokens * 0.75)
        if len(words) > word_limit:
            return " ".join(words[:word_limit])
        return text

    def rerank(self, query: str, chunks: List[Any], top_k: int = 5) -> List[Any]:
        """
        Reranks a list of chunks against a query. Returns top_k chunks.
        Adds 'reranker_score' to the metadata of each chunk.
        """
        if not chunks:
            return []
            
        # 1. Truncate text values
        truncated_chunks: List[Tuple[Any, str]] = []
        for chunk in chunks:
            text = chunk.get("text", "") if isinstance(chunk, dict) else getattr(chunk, "text", "")
            truncated_chunks.append((chunk, self._truncate_text(text)))

        # 2. Score chunks using cross-encoder or fallback
        if self.model is not None:
            try:
                pairs = [(query, text) for _, text in truncated_chunks]
                scores = self.model.predict(pairs)
                
                scored_chunks = []
                for score, (chunk, _) in zip(scores, truncated_chunks):
                    val = float(score)
                    
                    # Normalize scores (e.g. sigmoidal projection of logits if not in 0..1)
                    if val < 0.0 or val > 1.0:
                        val = float(1.0 / (1.0 + np.exp(-val)))
                        
                    # Inject score into chunk metadata
                    self._inject_score(chunk, val)
                    scored_chunks.append((chunk, val))
            except Exception as e:
                logger.error("cross_encoder_prediction_failed_using_fallback", error=str(e))
                scored_chunks = self._fallback_rerank(query, truncated_chunks)
        else:
            scored_chunks = self._fallback_rerank(query, truncated_chunks)

        # 3. Sort by scores descending
        scored_chunks.sort(key=lambda x: x[1], reverse=True)
        
        # 4. Return top_k
        return [chunk for chunk, _ in scored_chunks[:top_k]]

    def _fallback_rerank(self, query: str, truncated_chunks: List[Tuple[Any, str]]) -> List[Tuple[Any, float]]:
        """Fallback scorer using local SentenceTransformerEmbedder cosine similarity."""
        try:
            logger.info("executing_bi_encoder_fallback_similarity_ranking")
            query_emb = self.fallback_embedder.embed_query(query)
            
            texts = [text for _, text in truncated_chunks]
            chunk_embs = self.fallback_embedder.embed(texts)
            
            # Since vectors are L2 normalized, cosine similarity is the dot product
            scores = np.dot(chunk_embs, query_emb)
            
            scored_chunks = []
            for score, (chunk, _) in zip(scores, truncated_chunks):
                val = float(score)
                # Rescale from [-1, 1] to [0, 1]
                val = max(0.0, min(1.0, (val + 1.0) / 2.0))
                self._inject_score(chunk, val)
                scored_chunks.append((chunk, val))
            return scored_chunks
        except Exception as e:
            logger.critical("fallback_similarity_ranking_failed", error=str(e))
            # Fallback to simple index-order degradation
            scored_chunks = []
            for i, (chunk, _) in enumerate(truncated_chunks):
                val = float(1.0 / (i + 1.0))
                self._inject_score(chunk, val)
                scored_chunks.append((chunk, val))
            return scored_chunks

    def _inject_score(self, chunk: Any, score: float):
        """Injects reranker score value into dictionary or object metadata."""
        if isinstance(chunk, dict):
            if "metadata" not in chunk:
                chunk["metadata"] = {}
            chunk["metadata"]["reranker_score"] = score
        else:
            if not hasattr(chunk, "metadata") or chunk.metadata is None:
                chunk.metadata = {}
            chunk.metadata["reranker_score"] = score

    async def rerank_async(self, query: str, chunks: List[Any], top_k: int = 5) -> List[Any]:
        """Asynchronously compute scores in a thread pool executor."""
        return await asyncio.to_thread(self.rerank, query, chunks, top_k)
