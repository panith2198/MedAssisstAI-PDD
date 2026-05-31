import os
import numpy as np
from typing import List
from sentence_transformers import SentenceTransformer
from app.utils.logger import logger

class SentenceTransformerEmbedder:
    def __init__(self, model_name: str = "all-MiniLM-L6-v2", cache_dir: str = "models_cache", batch_size: int = 64):
        self.model_name = model_name
        self.embedding_dim = 384
        self.batch_size = batch_size
        
        # Define cache path absolute layout relative to project root
        base_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
        self.cache_dir = os.path.join(base_dir, cache_dir)
        os.makedirs(self.cache_dir, exist_ok=True)
        
        self.model = None
        self._load_model()

    def _load_model(self):
        """Loads model from the models_cache directory. Auto-downloads once if missing."""
        try:
            logger.info("loading_sentence_transformer_model", model_name=self.model_name, cache_dir=self.cache_dir)
            # Try offline loading first to avoid network checks/errors in offline/sandbox environments
            self.model = SentenceTransformer(self.model_name, cache_folder=self.cache_dir, local_files_only=True)
            logger.info("sentence_transformer_model_loaded_offline_successfully")
        except Exception as offline_err:
            logger.info("offline_load_failed_attempting_online_fetch", error=str(offline_err))
            try:
                self.model = SentenceTransformer(self.model_name, cache_folder=self.cache_dir, local_files_only=False)
                logger.info("sentence_transformer_model_loaded_successfully")
            except Exception as e:
                logger.error("sentence_transformer_cache_load_error", error=str(e))
                # Safe recovery step: try fallback download
                try:
                    logger.info("attempting_remote_download_sentence_transformer")
                    self.model = SentenceTransformer(self.model_name)
                    logger.info("remote_sentence_transformer_download_succeeded")
                except Exception as download_err:
                    logger.critical("sentence_transformer_download_failed", error=str(download_err))
                    raise download_err

    def embed(self, texts: List[str]) -> np.ndarray:
        """
        Embeds a list of text strings. Returns np.ndarray of shape (len(texts), 384) in float32.
        Gracefully handles empty/blank strings by filtering and zero-padding.
        """
        if not texts:
            return np.empty((0, self.embedding_dim), dtype=np.float32)

        valid_texts = []
        valid_indices = []
        
        # Filter empty/blank strings
        for idx, text in enumerate(texts):
            if text and text.strip():
                valid_texts.append(text)
                valid_indices.append(idx)

        embeddings = np.zeros((len(texts), self.embedding_dim), dtype=np.float32)
        if not valid_texts:
            return embeddings

        try:
            # Generate normalized L2 vectors suitable for Inner Product / Cosine FAISS indices
            valid_embeddings = self.model.encode(
                valid_texts,
                batch_size=self.batch_size,
                normalize_embeddings=True,
                show_progress_bar=False
            )
            
            # Map back valid embeddings to original text index locations
            for idx, embedding in zip(valid_indices, valid_embeddings):
                embeddings[idx] = embedding.astype(np.float32)
                
            return embeddings
        except Exception as e:
            logger.error("sentence_transformer_batch_encode_failed", error=str(e))
            raise e

    def embed_query(self, query: str) -> np.ndarray:
        """
        Embeds a single query string. Returns np.ndarray of shape (384,) in float32.
        """
        if not query or not query.strip():
            return np.zeros(self.embedding_dim, dtype=np.float32)

        try:
            embedding = self.model.encode(
                [query],
                normalize_embeddings=True,
                show_progress_bar=False
            )[0]
            return embedding.astype(np.float32)
        except Exception as e:
            logger.error("sentence_transformer_query_encode_failed", error=str(e))
            raise e
