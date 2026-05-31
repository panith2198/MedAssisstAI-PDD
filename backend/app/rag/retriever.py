from typing import List, Dict, Any, Tuple, Optional
from app.rag.vector_store import VectorStore
from app.rag.reranker import Reranker
from app.utils.logger import logger

class Retriever:
    @staticmethod
    async def retrieve_detailed(
        query: str, 
        top_k: int = 3, 
        collection_name: str = "medical_en", 
        filter_metadata: Optional[Dict[str, Any]] = None,
        rerank: bool = True
    ) -> Tuple[str, List[Dict[str, Any]]]:
        """
        Retrieves matching context chunks from VectorStore, optionally applying cross-encoder reranking.
        
        Returns:
            Tuple[formatted_context_string, list_of_raw_chunks]
        """
        logger.info("rag_retrieval_query_received", query_snippet=query[:60], collection=collection_name, rerank=rerank)
        
        try:
            # If reranking, fetch a wider pool of initial candidates
            fetch_k = max(top_k * 3, 15) if rerank else top_k
            
            results = await VectorStore.query_async(
                query_text=query,
                top_k=fetch_k,
                collection_name=collection_name,
                filter_metadata=filter_metadata
            )
            
            raw_chunks = []
            for item in results:
                raw_chunks.append({
                    "id": item["id"],
                    "text": item["document"],
                    "metadata": item["metadata"]
                })
                
            # Apply reranking if requested
            if rerank and raw_chunks:
                try:
                    reranker = Reranker()
                    raw_chunks = reranker.rerank(
                        query=query,
                        chunks=raw_chunks,
                        top_k=top_k
                    )
                except Exception as rerank_err:
                    logger.warning("retriever_reranking_failed_falling_back", error=str(rerank_err))
                    # Fallback to the top-k results from vector store directly
                    raw_chunks = raw_chunks[:top_k]
            else:
                raw_chunks = raw_chunks[:top_k]
                
            formatted_parts = []
            for item in raw_chunks:
                source = item["metadata"].get("source", "Unknown Source")
                category = item["metadata"].get("category", "General Medical")
                formatted_parts.append(
                    f"--- Source: {source} (Category: {category}) ---\n{item['text']}"
                )
                
            formatted_context = "\n\n".join(formatted_parts) if formatted_parts else "No medical context found."
            logger.info("rag_retrieval_successful", matches_count=len(raw_chunks))
            return formatted_context, raw_chunks
            
        except Exception as e:
            logger.error("rag_retrieval_error", query=query, error=str(e))
            return "No medical context found.", []

    @staticmethod
    async def retrieve(
        query: str, 
        top_k: int = 3, 
        collection_name: str = "medical_en", 
        filter_metadata: Optional[Dict[str, Any]] = None,
        rerank: bool = True
    ) -> str:
        """
        Helper method returning only the formatted context text for backward compatibility.
        """
        context, _ = await Retriever.retrieve_detailed(
            query=query,
            top_k=top_k,
            collection_name=collection_name,
            filter_metadata=filter_metadata,
            rerank=rerank
        )
        return context
