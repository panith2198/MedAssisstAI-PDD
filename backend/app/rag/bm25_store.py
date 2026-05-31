import os
import pickle
import asyncio
import string
from typing import List, Tuple, Dict, Any, Union, Optional
from rank_bm25 import BM25Okapi
from app.utils.logger import logger

class BM25Store:
    def __init__(self, persist_dir: str = "data/indexes/bm25"):
        # Resolve absolute path relative to backend root
        base_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
        self.persist_dir = os.path.join(base_dir, persist_dir)
        os.makedirs(self.persist_dir, exist_ok=True)
        
        self.bm25: Optional[BM25Okapi] = None
        self.chunk_ids: List[str] = []
        self.loaded_book_id: Optional[str] = None

    def _tokenize(self, text: str) -> List[str]:
        """Consistently tokenizes text for both indexing and searching."""
        text = text.lower()
        for char in string.punctuation:
            text = text.replace(char, " ")
        return [word for word in text.split() if word]

    def is_loaded(self, book_id: str) -> bool:
        """Checks if the index for a book is currently in memory."""
        return self.bm25 is not None and self.loaded_book_id == book_id

    def build(self, chunks: List[Union[Dict[str, Any], Any]]):
        """
        Tokenizes all chunk texts and constructs a BM25Okapi index over the corpus.
        Accepts list of dictionaries or objects containing 'id' and 'text'.
        """
        texts = []
        ids = []
        
        for chunk in chunks:
            if isinstance(chunk, dict):
                texts.append(chunk.get("text", ""))
                ids.append(chunk.get("id", ""))
            else:
                texts.append(getattr(chunk, "text", ""))
                ids.append(getattr(chunk, "id", ""))
                
        tokenized_corpus = [self._tokenize(txt) for txt in texts]
        self.bm25 = BM25Okapi(tokenized_corpus)
        self.chunk_ids = ids
        self.loaded_book_id = None
        
        logger.info("bm25_store_index_built", count=len(chunks))

    def search(self, query: str, top_k: int = 20) -> List[Tuple[str, float]]:
        """
        Tokenizes the query, runs sparse retrieval, and returns list of (chunk_id, bm25_score) tuples.
        """
        if self.bm25 is None or not self.chunk_ids:
            return []
            
        query_tokens = self._tokenize(query)
        scores = self.bm25.get_scores(query_tokens)
        
        scored_pairs = []
        for chunk_id, score in zip(self.chunk_ids, scores):
            if score > 0.0:  # Only include keyword matching items
                scored_pairs.append((chunk_id, float(score)))
                
        # Sort descending by score
        scored_pairs.sort(key=lambda x: x[1], reverse=True)
        return scored_pairs[:top_k]

    def _get_path(self, book_id: str) -> str:
        return os.path.join(self.persist_dir, f"book_{book_id}.pkl")

    def save_sync(self, book_id: str):
        """Synchronous serialization of BM25 store to disk."""
        if self.bm25 is None:
            logger.error("bm25_save_failed_missing_in_memory", book_id=book_id)
            return

        path = self._get_path(book_id)
        try:
            data = {
                "bm25": self.bm25,
                "chunk_ids": self.chunk_ids
            }
            with open(path, "wb") as f:
                pickle.dump(data, f)
            self.loaded_book_id = book_id
            logger.info("bm25_store_persisted_to_disk", book_id=book_id)
        except Exception as e:
            logger.error("bm25_store_persistence_failed", book_id=book_id, error=str(e))
            raise e

    async def save(self, book_id: str):
        """Asynchronously serialize the index using a thread pool."""
        await asyncio.to_thread(self.save_sync, book_id)

    def load_sync(self, book_id: str):
        """Synchronous read operation loading BM25 state from disk with integrity check."""
        path = self._get_path(book_id)
        if os.path.exists(path):
            try:
                with open(path, "rb") as f:
                    data = pickle.load(f)
                
                # Integrity verification
                assert "bm25" in data and "chunk_ids" in data, "Corrupted index payload"
                
                self.bm25 = data["bm25"]
                self.chunk_ids = data["chunk_ids"]
                self.loaded_book_id = book_id
                logger.info("bm25_store_loaded_from_disk", book_id=book_id, count=len(self.chunk_ids))
            except Exception as e:
                logger.error("bm25_store_load_failed_corrupt_file", book_id=book_id, error=str(e))
                # Re-raise to trigger Celery re-indexing
                raise e
        else:
            logger.warning("bm25_store_file_not_found_on_disk", book_id=book_id)

    async def load(self, book_id: str):
        """Asynchronously load index from disk using a thread pool."""
        await asyncio.to_thread(self.load_sync, book_id)

    def delete_sync(self, book_id: str):
        """Synchronous delete of BM25 file from disk."""
        path = self._get_path(book_id)
        if os.path.exists(path):
            os.remove(path)
            logger.info("bm25_store_file_deleted_from_disk", book_id=book_id)
        if self.loaded_book_id == book_id:
            self.bm25 = None
            self.chunk_ids = []
            self.loaded_book_id = None

    async def delete(self, book_id: str):
        """Asynchronously delete index files from disk using a thread pool."""
        await asyncio.to_thread(self.delete_sync, book_id)
