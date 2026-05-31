import asyncio
from typing import List, Dict, Any, Tuple, Optional
from app.rag.faiss_store import FAISSStore
from app.rag.bm25_store import BM25Store
from app.rag.sentence_transformer import SentenceTransformerEmbedder
from app.utils.logger import logger

# Store cache maps keyed by book_id to fulfill the requirement:
# "One FAISS/BM25 store instance per book — managed by a dict keyed by book_id."
_faiss_stores: Dict[str, FAISSStore] = {}
_bm25_stores: Dict[str, BM25Store] = {}

def get_faiss_store(book_id: str) -> FAISSStore:
    if book_id not in _faiss_stores:
        _faiss_stores[book_id] = FAISSStore()
    return _faiss_stores[book_id]

def get_bm25_store(book_id: str) -> BM25Store:
    if book_id not in _bm25_stores:
        _bm25_stores[book_id] = BM25Store()
    return _bm25_stores[book_id]

class HybridRetriever:
    def __init__(self, rrf_k: int = 60):
        self.rrf_k = rrf_k
        self.embedder = SentenceTransformerEmbedder()

    async def retrieve(self, query: str, book_id: str, top_n: int = 20) -> List[Tuple[str, float]]:
        """
        Retrieves matching chunks from both FAISS and BM25 in parallel, 
        combining and ranking them using Reciprocal Rank Fusion (RRF).
        Falls back gracefully if only one index type exists or is loaded.
        """
        faiss_store = get_faiss_store(book_id)
        bm25_store = get_bm25_store(book_id)
        
        # 1. Parallel lazy load from disk if files exist and are not in memory
        load_tasks = []
        if not faiss_store.is_loaded(book_id):
            load_tasks.append(faiss_store.load(book_id))
        if not bm25_store.is_loaded(book_id):
            load_tasks.append(bm25_store.load(book_id))
        if load_tasks:
            await asyncio.gather(*load_tasks, return_exceptions=True)

        # 2. Embed the query vector in a thread pool (CPU bound)
        query_vector = await asyncio.to_thread(self.embedder.embed_query, query)

        # 3. Execute searches concurrently in thread executors
        async def search_faiss() -> List[Tuple[str, float]]:
            if faiss_store.index is None:
                return []
            try:
                return await asyncio.to_thread(faiss_store.search, query_vector, top_n)
            except Exception as e:
                logger.error("hybrid_retriever_faiss_search_error", book_id=book_id, error=str(e))
                return []

        async def search_bm25() -> List[Tuple[str, float]]:
            if bm25_store.bm25 is None:
                return []
            try:
                return await asyncio.to_thread(bm25_store.search, query, top_n)
            except Exception as e:
                logger.error("hybrid_retriever_bm25_search_error", book_id=book_id, error=str(e))
                return []

        dense_results, sparse_results = await asyncio.gather(search_faiss(), search_bm25())

        # If both indices failed to load or returned no matches, return empty
        if not dense_results and not sparse_results:
            logger.warning("hybrid_retriever_no_matches_found", book_id=book_id, query=query[:50])
            return []

        # 4. Apply Reciprocal Rank Fusion (RRF)
        # score = Sum(1 / (k + rank))
        rrf_scores: Dict[str, float] = {}

        # Dense ranking processing
        for rank, (chunk_id, _) in enumerate(dense_results, start=1):
            rrf_scores[chunk_id] = rrf_scores.get(chunk_id, 0.0) + (1.0 / (self.rrf_k + rank))

        # Sparse ranking processing
        for rank, (chunk_id, _) in enumerate(sparse_results, start=1):
            rrf_scores[chunk_id] = rrf_scores.get(chunk_id, 0.0) + (1.0 / (self.rrf_k + rank))

        # Sort combined results descending by fused score
        sorted_results = sorted(rrf_scores.items(), key=lambda x: x[1], reverse=True)
        
        logger.info(
            "hybrid_retriever_rrf_completed", 
            book_id=book_id, 
            dense_count=len(dense_results), 
            sparse_count=len(sparse_results), 
            total_fused=len(sorted_results)
        )
        return sorted_results[:top_n]
