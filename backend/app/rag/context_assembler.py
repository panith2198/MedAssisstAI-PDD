import json
from typing import List, Dict, Any, Tuple, Optional
from pydantic import BaseModel
from sqlalchemy import select
from app.db.session import AsyncSessionLocal
from app.models.prompt_template import PromptTemplate
from app.utils.cache import cache
from app.utils.logger import logger

# Conditional tiktoken import with manual count fallback
try:
    import tiktoken
    HAS_TIKTOKEN = True
except ImportError:
    HAS_TIKTOKEN = False

# Hardcoded fallback templates to support clean operation when DB table is not yet migrated/seeded
DEFAULT_TEMPLATES = {
    "lab": (
        "System: You are MedAssist AI, a professional clinical assistant. "
        "Use the following retrieved medical context guidelines and the patient's lab report details to answer the question.\n\n"
        "Patient Health Profile:\n"
        "- Age: {{ patient_info.age | default('N/A') }}\n"
        "- Gender: {{ patient_info.gender | default('N/A') }}\n"
        "- Chronic Conditions: {{ patient_info.chronic_conditions | default('None') }}\n"
        "- Allergies: {{ patient_info.allergies | default('None') }}\n\n"
        "Extracted Biomarkers:\n"
        "{% for bm in biomarkers %}\n"
        "- {{ bm.name }}: {{ bm.value }} {{ bm.unit }} (Ref: {{ bm.reference_low | default('N/A') }} - {{ bm.reference_high | default('N/A') }}) | Status: {{ bm.status }} | Flag: {{ bm.flag | default('None') }}\n"
        "{% endfor %}\n\n"
        "Retrieved Reference Context:\n"
        "{% for chunk in chunks %}\n"
        "--- Reference Source {{ loop.index }} (Reranker Score: {{ (chunk.metadata | default({})).reranker_score | default('0.0') }}) ---\n"
        "{{ chunk.text }}\n"
        "{% endfor %}\n\n"
        "History: {{ history }}\n\n"
        "Question: {{ question }}\n\n"
        "Response:"
    ),
    "general": (
        "System: You are MedAssist AI, a helpful health assistant.\n\n"
        "Context:\n"
        "{% for chunk in chunks %}\n"
        "--- Source Chunk (Reranker Score: {{ (chunk.metadata | default({})).reranker_score | default('0.0') }}) ---\n"
        "{{ chunk.text }}\n"
        "{% endfor %}\n\n"
        "History: {{ history }}\n\n"
        "Question: {{ question }}\n\n"
        "Response:"
    ),
    "symptom": (
        "System: You are MedAssist AI, a helpful clinical health assistant. "
        "Use the following retrieved medical context guidelines to answer the patient's questions about their symptoms.\n\n"
        "Context:\n"
        "{% for chunk in chunks %}\n"
        "--- Source Chunk (Reranker Score: {{ (chunk.metadata | default({})).reranker_score | default('0.0') }}) ---\n"
        "{{ chunk.text }}\n"
        "{% endfor %}\n\n"
        "History: {{ history }}\n\n"
        "Question: {{ question }}\n\n"
        "Response:"
    )
}

class AssembledPrompt(BaseModel):
    text: str
    token_count: int
    template_version: str

async def load_active_template(mode: str) -> Tuple[str, str]:
    """
    Loads active prompt template from Redis cache or queries PromptTemplate table.
    Falls back to default templates if database table query fails.
    """
    cache_key = f"prompt_template:{mode}"
    
    # 1. Try fetching from Redis cache
    cached_data = await cache.get(cache_key)
    if cached_data:
        try:
            payload = json.loads(cached_data)
            return payload["template_text"], payload["version"]
        except Exception as e:
            logger.warning("failed_to_parse_cached_prompt_template", mode=mode, error=str(e))

    # 2. Query database table via SQLAlchemy
    template_text = None
    version = "1.0.0"
    
    try:
        async with AsyncSessionLocal() as session:
            stmt = select(PromptTemplate).where(
                PromptTemplate.mode == mode,
                PromptTemplate.is_active == True
            )
            result = await session.execute(stmt)
            db_template = result.scalars().first()
            
            if db_template:
                template_text = db_template.template_text
                version = db_template.version
    except Exception as e:
        logger.warning(
            "prompt_template_db_query_failed_falling_back_to_defaults", 
            mode=mode, 
            error=str(e)
        )

    # 3. Apply default template fallback if none returned from DB
    if not template_text:
        template_text = DEFAULT_TEMPLATES.get(mode) or DEFAULT_TEMPLATES.get("general") or ""
        version = "default-1.0.0"

    # 4. Cache template in Redis for 60 seconds
    try:
        payload = {"template_text": template_text, "version": version}
        await cache.set(cache_key, json.dumps(payload), expire=60)
    except Exception as cache_err:
        logger.error("failed_to_cache_prompt_template", mode=mode, error=str(cache_err))

    return template_text, version

async def invalidate_template_cache(mode: str) -> bool:
    """Invalidates the Redis cache key for a specific template mode."""
    cache_key = f"prompt_template:{mode}"
    logger.info("invalidating_prompt_template_cache", mode=mode)
    return await cache.delete(cache_key)

class ContextAssembler:
    def __init__(self, context_window: int = 4096, max_new_tokens: int = 512, safety_margin: int = 100):
        self.context_window = context_window
        self.max_new_tokens = max_new_tokens
        self.safety_margin = safety_margin
        
        # Configure Jinja2 Environment with autoescape DISABLED to prevent prompt corruption.
        # finalize=lambda x: "" if x is None else x renders None values as empty strings.
        from jinja2 import Environment
        self.jinja_env = Environment(
            autoescape=False,
            finalize=lambda x: "" if x is None else x
        )

    def count_tokens(self, text: str) -> int:
        """Counts total prompt tokens using tiktoken, falling back to estimation if unavailable."""
        if HAS_TIKTOKEN:
            try:
                encoding = tiktoken.get_encoding("cl100k_base")
                return len(encoding.encode(text))
            except Exception as e:
                logger.warning("tiktoken_encoding_failed_falling_back_to_estimator", error=str(e))
                
        # Fallback approximation: ~1.3 tokens per word
        return int(len(text.split()) * 1.3)

    def render(self, template_str: str, context_vars: Dict[str, Any]) -> str:
        """Renders prompt string using the Jinja2 engine."""
        template = self.jinja_env.from_string(template_str)
        return template.render(**context_vars)

    async def assemble(
        self, 
        mode: str, 
        chunks: List[Any], 
        question: str, 
        history: str = "", 
        biomarkers: Optional[List[Dict[str, Any]]] = None,
        patient_info: Optional[Dict[str, Any]] = None
    ) -> AssembledPrompt:
        """
        Loads prompt template, renders parameters, and truncates whole lowest-scoring chunks 
        from the end iteratively to enforce context budget constraints.
        """
        # Load active template text and model version
        template_text, version = await load_active_template(mode)
        
        # Enforce budget limit: context_window - max_new_tokens - safety_margin
        budget = self.context_window - self.max_new_tokens - self.safety_margin
        
        # Normalize chunks to standard dicts with text and metadata to support templates safely
        normalized_chunks = []
        for c in chunks:
            if isinstance(c, dict):
                normalized_chunks.append({
                    "id": c.get("id", "unknown"),
                    "text": c.get("text", c.get("document", "")),
                    "metadata": c.get("metadata") or {}
                })
            else:
                normalized_chunks.append({
                    "id": getattr(c, "id", "unknown"),
                    "text": getattr(c, "text", getattr(c, "document", "")),
                    "metadata": getattr(c, "metadata", {}) or {}
                })
                
        # Create mutable copy of chunks for safe pop/drop operations
        active_chunks = list(normalized_chunks)
        
        while True:
            context_vars = {
                "chunks": active_chunks,
                "history": history,
                "question": question,
                "biomarkers": biomarkers or [],
                "patient_info": patient_info or {}
            }
            
            rendered = self.render(template_text, context_vars)
            token_count = self.count_tokens(rendered)
            
            # If prompt fits within the token budget, or we run out of chunks to drop
            if token_count <= budget or not active_chunks:
                logger.info(
                    "prompt_assembled_successfully", 
                    mode=mode, 
                    token_count=token_count, 
                    budget=budget, 
                    chunks_used=len(active_chunks)
                )
                return AssembledPrompt(
                    text=rendered,
                    token_count=token_count,
                    template_version=version
                )
                
            # Drop lowest-scoring chunk (at the end of the sorted list)
            dropped = active_chunks.pop()
            dropped_id = dropped.get("id") if isinstance(dropped, dict) else getattr(dropped, "id", "unknown")
            logger.info("prompt_budget_exceeded_dropping_chunk", dropped_chunk_id=dropped_id, current_tokens=token_count, limit=budget)
