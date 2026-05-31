from pydantic import BaseModel, Field
from typing import List, Optional

class KnowledgeIngestRequest(BaseModel):
    title: str = Field(..., min_length=1, description="Title of the document")
    url: str = Field(..., min_length=1, description="URL path to retrieve the document")
    category: str = Field(..., min_length=1, description="Category of document (e.g. guideline, lab_reference)")
    language: str = Field("en", min_length=2, max_length=10, description="Document language")

class KnowledgeIngestResponse(BaseModel):
    document_id: str
    chunks_indexed: int

class KnowledgeSearchResultItem(BaseModel):
    title: str
    content: str
    score: float

class KnowledgeSearchResponse(BaseModel):
    results: List[KnowledgeSearchResultItem]
