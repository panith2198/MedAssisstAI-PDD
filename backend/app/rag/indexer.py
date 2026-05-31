import os
import datetime
import hashlib
from typing import List, Dict, Any, Optional
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.models.knowledge import KnowledgeDocument
from app.rag.vector_store import VectorStore
from app.utils.logger import logger

class Indexer:
    @staticmethod
    def calculate_checksum(file_path: str) -> str:
        """Computes the SHA256 checksum of a file to prevent redundant indexing."""
        sha256 = hashlib.sha256()
        with open(file_path, "rb") as f:
            while True:
                data = f.read(65536)
                if not data:
                    break
                sha256.update(data)
        return sha256.hexdigest()

    @staticmethod
    def chunk_text(text: str, chunk_size: int = 1000, overlap: int = 100) -> List[str]:
        """
        Chunks text into character overlapping segments respecting word boundaries.
        """
        # Normalize whitespace
        text = " ".join(text.split())
        if not text:
            return []
        
        chunks = []
        start = 0
        while start < len(text):
            if len(text) - start <= chunk_size:
                chunks.append(text[start:])
                break
                
            # Attempt to end the chunk on a space boundary
            end = start + chunk_size
            space_idx = text.rfind(" ", start, end)
            if space_idx != -1 and space_idx > start + chunk_size - overlap:
                end = space_idx
                
            chunks.append(text[start:end].strip())
            start = end - overlap
            if start >= end:
                start = end
                
        return chunks

    @classmethod
    async def ingest_file(cls, file_path: str, db_session: AsyncSession) -> Optional[Dict[str, Any]]:
        """
        Ingests a PDF/TXT medical guide into the vector store and database.
        Checks checksum first for idempotency.
        """
        if not os.path.exists(file_path):
            logger.error("indexer_file_not_found", file_path=file_path)
            return None
            
        checksum = cls.calculate_checksum(file_path)
        
        # Check if already indexed
        result = await db_session.execute(
            select(KnowledgeDocument).where(KnowledgeDocument.checksum == checksum)
        )
        existing_doc = result.scalar_one_or_none()
        if existing_doc:
            logger.info("indexer_file_already_indexed", file_path=file_path, checksum=checksum)
            return {
                "status": "skipped",
                "document_id": existing_doc.id,
                "title": existing_doc.title,
                "chunk_count": existing_doc.chunk_count
            }
            
        # Parse file based on extension
        ext = os.path.splitext(file_path)[1].lower()
        title = os.path.basename(file_path)
        
        try:
            if ext == ".pdf":
                with open(file_path, "rb") as f:
                    pdf_bytes = f.read()
                from app.parsers.pdf_parser import PDFParser
                parsed_pdf = PDFParser.parse_pdf(pdf_bytes)
                text_content = parsed_pdf["full_text"]
            elif ext == ".txt":
                with open(file_path, "r", encoding="utf-8", errors="ignore") as f:
                    text_content = f.read()
            else:
                logger.warning("indexer_unsupported_file_format", file_path=file_path, ext=ext)
                return None
        except Exception as parse_err:
            logger.error("indexer_file_parse_error", file_path=file_path, error=str(parse_err))
            return None
            
        chunks = cls.chunk_text(text_content)
        if not chunks:
            logger.warning("indexer_empty_file_skipped", file_path=file_path)
            return None
            
        # Determine metadata category and language
        parent_dir = os.path.dirname(file_path)
        category = os.path.basename(parent_dir) or "general"
        
        # Detect language if possible
        try:
            from app.rag.query_preprocessor import QueryPreprocessor
            language = QueryPreprocessor.detect_language(text_content[:200])
        except Exception:
            language = "en"
            
        # Add chunks to VectorStore
        chunk_ids = [f"{checksum}_c{i}" for i in range(len(chunks))]
        metadatas = [
            {
                "source": file_path,
                "category": category,
                "language": language,
                "title": title
            }
            for _ in range(len(chunks))
        ]
        
        # Determine target collection based on language
        collection_name = f"medical_{language}" if language in ["en", "hi"] else "medical_en"
        
        await VectorStore.add_documents_async(
            texts=chunks,
            metadatas=metadatas,
            ids=chunk_ids,
            collection_name=collection_name
        )
        
        # Register in KnowledgeDocument DB Table
        new_doc = KnowledgeDocument(
            title=title,
            source=file_path,
            category=category,
            language=language,
            chunk_count=len(chunks),
            checksum=checksum,
            indexed_at=datetime.datetime.now(datetime.timezone.utc)
        )
        db_session.add(new_doc)
        await db_session.commit()
        await db_session.refresh(new_doc)
        
        logger.info("indexer_file_indexed_successfully", title=title, chunks=len(chunks), doc_id=new_doc.id)
        
        return {
            "status": "indexed",
            "document_id": new_doc.id,
            "title": new_doc.title,
            "chunk_count": new_doc.chunk_count
        }

    @classmethod
    async def ingest_directory(cls, dir_path: str, db_session: AsyncSession) -> List[Dict[str, Any]]:
        """Ingests all PDF/TXT files in a directory recursively."""
        results = []
        if not os.path.exists(dir_path):
            logger.warning("indexer_directory_does_not_exist", dir_path=dir_path)
            return results
            
        for root, _, files in os.walk(dir_path):
            for file in files:
                if file.lower().endswith((".pdf", ".txt")):
                    file_path = os.path.join(root, file)
                    res = await cls.ingest_file(file_path, db_session)
                    if res:
                        results.append(res)
                        
        return results
