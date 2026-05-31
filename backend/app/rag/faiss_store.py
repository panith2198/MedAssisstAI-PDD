import os
import json
import asyncio
from typing import List, Tuple, Optional
import numpy as np
import faiss
from app.utils.logger import logger

class FAISSStore:
    def __init__(self, persist_dir: str = "data/indexes/faiss"):
        # Set absolute path relative to backend root
        base_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
        self.persist_dir = os.path.join(base_dir, persist_dir)
        os.makedirs(self.persist_dir, exist_ok=True)
        
        self.index: Optional[faiss.Index] = None
        self.chunk_ids: List[str] = []
        self.loaded_book_id: Optional[str] = None

    def is_loaded(self, book_id: str) -> bool:
        """Checks if the index for a book is currently in memory."""
        return self.index is not None and self.loaded_book_id == book_id

    def create(self, dim: int = 384):
        """Creates a new IndexFlatIP with the given embedding dimension."""
        self.index = faiss.IndexFlatIP(dim)
        self.chunk_ids = []
        self.loaded_book_id = None
        logger.info("faiss_store_created_new_index", dim=dim)

    def add(self, embeddings: np.ndarray, chunk_ids: List[str]):
        """
        Adds normalized float32 vectors to the index and maps them to chunk IDs.
        Enforces that the index count matches mapping size.
        """
        if self.index is None:
            self.create(dim=embeddings.shape[1])
            
        # Ensure float32 format
        embeddings = embeddings.astype(np.float32)
        
        self.index.add(embeddings)
        self.chunk_ids.extend(chunk_ids)
        
        # Safety assertion: mapping count must match index total
        assert self.index.ntotal == len(self.chunk_ids), \
            f"FAISS index count ({self.index.ntotal}) does not match chunk mapping size ({len(self.chunk_ids)})"
        
        logger.info("faiss_store_vectors_added", added=len(chunk_ids), total=self.index.ntotal)

    def search(self, query_vector: np.ndarray, top_k: int = 20) -> List[Tuple[str, float]]:
        """
        Performs vector search in FAISS and returns list of (chunk_id, similarity_score) tuples.
        """
        if self.index is None or self.index.ntotal == 0:
            return []
            
        # Ensure query vector is shaped (1, dim) and float32
        query_vector = query_vector.reshape(1, -1).astype(np.float32)
        
        search_k = min(self.index.ntotal, top_k)
        distances, indices = self.index.search(query_vector, search_k)
        
        results = []
        for score, idx in zip(distances[0], indices[0]):
            if idx == -1 or idx >= len(self.chunk_ids):
                continue
            results.append((self.chunk_ids[idx], float(score)))
            
        return results

    def _get_paths(self, book_id: str) -> Tuple[str, str]:
        index_file = os.path.join(self.persist_dir, f"book_{book_id}.index")
        map_file = os.path.join(self.persist_dir, f"book_{book_id}_map.json")
        return index_file, map_file

    def save_sync(self, book_id: str):
        """Synchronous write operation to persist FAISS index and map to disk."""
        if self.index is None:
            logger.error("faiss_save_failed_missing_in_memory", book_id=book_id)
            return

        index_file, map_file = self._get_paths(book_id)
        try:
            faiss.write_index(self.index, index_file)
            with open(map_file, "w") as f:
                json.dump(self.chunk_ids, f)
            self.loaded_book_id = book_id
            logger.info("faiss_store_persisted_to_disk", book_id=book_id)
        except Exception as e:
            logger.error("faiss_store_persistence_failed", book_id=book_id, error=str(e))
            raise e

    async def save(self, book_id: str):
        """Asynchronously serialize the index to disk using a thread pool."""
        await asyncio.to_thread(self.save_sync, book_id)

    def load_sync(self, book_id: str):
        """Synchronous read operation to load FAISS index and map from disk."""
        index_file, map_file = self._get_paths(book_id)
        if os.path.exists(index_file) and os.path.exists(map_file):
            try:
                self.index = faiss.read_index(index_file)
                with open(map_file, "r") as f:
                    self.chunk_ids = json.load(f)
                self.loaded_book_id = book_id
                logger.info("faiss_store_loaded_from_disk", book_id=book_id, ntotal=self.index.ntotal)
            except Exception as e:
                logger.error("faiss_store_load_failed", book_id=book_id, error=str(e))
                raise e
        else:
            logger.warning("faiss_store_files_not_found_on_disk", book_id=book_id)

    async def load(self, book_id: str):
        """Asynchronously load the index from disk using a thread pool."""
        await asyncio.to_thread(self.load_sync, book_id)

    def delete_sync(self, book_id: str):
        """Synchronous removal of index files from disk."""
        index_file, map_file = self._get_paths(book_id)
        deleted = False
        for path in (index_file, map_file):
            if os.path.exists(path):
                os.remove(path)
                deleted = True
        if self.loaded_book_id == book_id:
            self.index = None
            self.chunk_ids = []
            self.loaded_book_id = None
        if deleted:
            logger.info("faiss_store_files_deleted_from_disk", book_id=book_id)

    async def delete(self, book_id: str):
        """Asynchronously delete index files from disk using a thread pool."""
        await asyncio.to_thread(self.delete_sync, book_id)
