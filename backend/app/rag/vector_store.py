import os
import pickle
import asyncio
import string
from typing import List, Dict, Any, Optional
import numpy as np
import faiss
from rank_bm25 import BM25Okapi
from app.config import settings
from app.rag.sentence_transformer import SentenceTransformerEmbedder
from app.utils.logger import logger

class VectorStore:
    _embedder_instance = None
    _indices = {}
    _docs = {}
    _bm25_indices = {}

    @classmethod
    def _get_embedder(cls) -> SentenceTransformerEmbedder:
        if cls._embedder_instance is None:
            cls._embedder_instance = SentenceTransformerEmbedder()
        return cls._embedder_instance

    @classmethod
    def _get_paths(cls, collection_name: str) -> tuple[str, str]:
        # Generate persistent file paths inside settings.CHROMA_PERSIST_DIRECTORY
        clean_name = collection_name.lower().replace("-", "_").strip()
        os.makedirs(settings.CHROMA_PERSIST_DIRECTORY, exist_ok=True)
        index_path = os.path.join(settings.CHROMA_PERSIST_DIRECTORY, f"{clean_name}.faiss")
        data_path = os.path.join(settings.CHROMA_PERSIST_DIRECTORY, f"{clean_name}.pkl")
        return index_path, data_path

    @classmethod
    def _load_collection(cls, collection_name: str):
        if collection_name in cls._indices:
            return

        index_path, data_path = cls._get_paths(collection_name)
        
        if os.path.exists(index_path) and os.path.exists(data_path):
            try:
                # Load FAISS Index
                cls._indices[collection_name] = faiss.read_index(index_path)
                
                # Load Metadata and Document list
                with open(data_path, "rb") as f:
                    data = pickle.load(f)
                cls._docs[collection_name] = data.get("documents", [])
                
                # Rebuild BM25 index from corpus
                documents = cls._docs[collection_name]
                if documents:
                    tokenized_corpus = [cls._tokenize(doc["text"]) for doc in documents]
                    cls._bm25_indices[collection_name] = BM25Okapi(tokenized_corpus)
                else:
                    cls._bm25_indices[collection_name] = None
                    
                logger.info("vector_store_collection_loaded", collection=collection_name, count=len(documents))
            except Exception as e:
                logger.error("vector_store_load_failed_initializing_empty", collection=collection_name, error=str(e))
                cls._initialize_empty_collection(collection_name)
        else:
            cls._initialize_empty_collection(collection_name)

    @classmethod
    def get_collection(cls, collection_name: str):
        """Fetch and ensure collection is loaded. Returns FAISS index for compatibility."""
        cls._load_collection(collection_name)
        return cls._indices[collection_name]

    @classmethod
    def _initialize_empty_collection(cls, collection_name: str):
        # IndexFlatIP uses Inner Product (Cosine similarity when vectors are normalized)
        cls._indices[collection_name] = faiss.IndexFlatIP(384)
        cls._docs[collection_name] = []
        cls._bm25_indices[collection_name] = None
        logger.info("vector_store_initialized_empty_collection", collection=collection_name)

    @classmethod
    def _save_collection(cls, collection_name: str):
        index_path, data_path = cls._get_paths(collection_name)
        try:
            index = cls._indices.get(collection_name)
            documents = cls._docs.get(collection_name, [])
            
            if index is not None:
                faiss.write_index(index, index_path)
                
            with open(data_path, "wb") as f:
                pickle.dump({"documents": documents}, f)
                
            logger.info("vector_store_collection_saved_successfully", collection=collection_name, count=len(documents))
        except Exception as e:
            logger.critical("vector_store_save_failed", collection=collection_name, error=str(e))

    @classmethod
    def _tokenize(cls, text: str) -> List[str]:
        """Simple tokenizer that lowercases, removes punctuation, and splits by word."""
        text = text.lower()
        for char in string.punctuation:
            text = text.replace(char, " ")
        return [word for word in text.split() if word]

    @classmethod
    def add_documents(cls, texts: List[str], metadatas: List[Dict[str, Any]], ids: List[str], collection_name: str = "medical_en"):
        """
        Embeds texts using SentenceTransformerEmbedder and registers them in both
        the FAISS vector index and the BM25 keyword search index.
        """
        if not texts:
            return

        cls._load_collection(collection_name)
        embedder = cls._get_embedder()
        
        # 1. Generate L2-normalized embeddings (numpy float32 array)
        embeddings = embedder.embed(texts)
        
        # 2. Add vectors to FAISS index
        index = cls._indices[collection_name]
        index.add(embeddings)
        
        # 3. Add to docs storage list
        documents = cls._docs[collection_name]
        for i, (text, metadata, doc_id) in enumerate(zip(texts, metadatas, ids)):
            documents.append({
                "id": doc_id,
                "text": text,
                "metadata": metadata
            })
            
        # 4. Rebuild the BM25 index on the updated tokenized corpus
        tokenized_corpus = [cls._tokenize(doc["text"]) for doc in documents]
        cls._bm25_indices[collection_name] = BM25Okapi(tokenized_corpus)
        
        # 5. Persist the updated indices to disk
        cls._save_collection(collection_name)

    @classmethod
    def query(cls, query_text: str, top_k: int = 3, collection_name: str = "medical_en", filter_metadata: Optional[Dict[str, Any]] = None) -> List[Dict[str, Any]]:
        """
        Queries both FAISS and BM25 indices. Performs Reciprocal Rank Fusion (RRF)
        to combine dense semantic results and sparse keyword search results.
        Supports metadata filter dictionaries.
        """
        cls._load_collection(collection_name)
        documents = cls._docs[collection_name]
        
        if not documents:
            return []
            
        # Pre-filter candidate indices using metadata filter
        candidate_indices = []
        for idx, doc in enumerate(documents):
            match = True
            if filter_metadata:
                for k, v in filter_metadata.items():
                    if doc["metadata"].get(k) != v:
                        match = False
                        break
            if match:
                candidate_indices.append(idx)
                
        if not candidate_indices:
            return []

        # 1. FAISS vector search
        embedder = cls._get_embedder()
        query_vector = embedder.embed_query(query_text).reshape(1, -1)
        index = cls._indices[collection_name]
        
        # Search for a higher candidate count to ensure we get matching files after metadata filtering
        search_k = min(len(documents), max(top_k * 5, 20))
        distances, indices = index.search(query_vector, search_k)
        
        faiss_ranks = {}
        rank_counter = 1
        for idx in indices[0]:
            if idx == -1 or idx >= len(documents):
                continue
            if idx in candidate_indices:
                faiss_ranks[idx] = rank_counter
                rank_counter += 1

        # 2. BM25 keyword search
        bm25_ranks = {}
        bm25 = cls._bm25_indices[collection_name]
        if bm25:
            tokenized_query = cls._tokenize(query_text)
            scores = bm25.get_scores(tokenized_query)
            sorted_indices = np.argsort(scores)[::-1]
            rank_counter = 1
            for idx in sorted_indices:
                if scores[idx] <= 0:  # Skip completely non-matching documents
                    continue
                if idx in candidate_indices:
                    bm25_ranks[idx] = rank_counter
                    rank_counter += 1

        # 3. Reciprocal Rank Fusion (RRF) combining rankings
        # Score = 1 / (60 + faiss_rank) + 1 / (60 + bm25_rank)
        rrf_scores = {}
        for idx in candidate_indices:
            score = 0.0
            if idx in faiss_ranks:
                score += 1.0 / (60.0 + faiss_ranks[idx])
            if idx in bm25_ranks:
                score += 1.0 / (60.0 + bm25_ranks[idx])
                
            if score > 0.0:
                rrf_scores[idx] = score

        # Sort candidate indices by highest RRF score
        sorted_rrf = sorted(rrf_scores.items(), key=lambda x: x[1], reverse=True)
        
        # Build results
        results = []
        for idx, rrf_score in sorted_rrf[:top_k]:
            doc = documents[idx]
            # Convert RRF score to a distance metric (lower is closer/better)
            results.append({
                "id": doc["id"],
                "document": doc["text"],
                "metadata": doc["metadata"],
                "distance": float(1.0 - rrf_score)
            })
            
        return results

    @classmethod
    async def add_documents_async(cls, texts: List[str], metadatas: List[Dict[str, Any]], ids: List[str], collection_name: str = "medical_en"):
        """Asynchronously index documents using a thread pool executor."""
        await asyncio.to_thread(cls.add_documents, texts, metadatas, ids, collection_name)

    @classmethod
    async def query_async(cls, query_text: str, top_k: int = 3, collection_name: str = "medical_en", filter_metadata: Optional[Dict[str, Any]] = None) -> List[Dict[str, Any]]:
        """Asynchronously query documents using a thread pool executor."""
        return await asyncio.to_thread(cls.query, query_text, top_k, collection_name, filter_metadata)
