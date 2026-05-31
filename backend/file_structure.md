# 📁 MedAssist AI Complete Backend Directory & Architecture Blueprint

This document details the complete, recursive file structure and modular architecture of the **MedAssist AI Backend Core** root directory.

---

## 🏛 1. High-Level Backend Directory Map

```text
backend/
├── app/                  # FastAPI Application Core
├── chroma_db/            # Chroma Vector DB Persistent Storage
├── data/                 # Dynamic system storage (indexes and media uploads)
├── knowledge_base/       # Source datasets for RAG Vector Ingestion
├── models/               # Local LLM GGUF binaries and NLP translators
├── models_cache/         # Transformers models cached weights
├── scripts/              # Database management & seed scripts
├── tests/                # Comprehensive test suite (Unit & Integration)
├── tmp/                  # Temp storage for document processing
├── Dockerfile            # Production-grade multi-stage container manifest
├── Makefile              # Automation CLI CLI orchestrator
├── alembic.ini           # Database schema migrations configurator
├── nginx.conf            # Nginx proxy forwarding configuration
├── requirements.txt      # Version-locked python packages
├── start.py              # Parallel Uvicorn/Celery concurrent launch daemon
└── file_structure.md     # Complete backend directory map (This document)
```

---

## 📂 2. Meticulous Package & Sub-Folder Directory Guide

### 🧱 2.1 `app/` — Application Core (FastAPI & Celery)
* **`app/api/v1/`** — Versioned REST Routing Layer:
  * `router.py`: Central routing mapping registry.
  * `auth.py`: Token generation, OAuth2 schemes, credential verification, and refresh handlers.
  * `chat.py`: Clinical dialog agent endpoints and patient session interactions.
  * `diet_med.py`: Medication CRUD reminders, automated daily logs reset, and clinical dietary rules.
  * `knowledge.py`: Direct ingestion, vectorization trigger, and document management.
  * `lab_reports.py`: Multipart PDF/Image report upload, parsing pipelines, and biomarker timelines.
  * `symptoms.py`: Symptom extraction, diagnosis generation, and triage recommendations.
  * `users.py`: Profile retrievals, preferences update, and demographic updates.
  * `admin.py`: Administrative dashboard statistics, health profiles, and system diagnostic controls.
* **`app/services/`** — Business Logic Orchestration:
  * `auth_service.py`: Password hashing, JWT token signature, validation, and token revocation logic.
  * `chat_service.py`: Multi-turn conversational memory, clinical context formatting, and GGUF fallback bindings.
  * `lab_report_service.py`: OCR trigger, key-value extraction matching, normal range classifications, and timelines.
  * `symptom_service.py`: Clinical entity extraction (NER), triage urgency calculations, and emergency triggers.
  * `translation_service.py`: Automatic locale detection and translation loops mapping back to English before parsing.
  * `notification_service.py`: Interceptor database triggers to append patient compliance logs.
  * `user_service.py`: User account profile modifications, security settings, and preference maps.
  * `audit_service.py`: Secure security tracking of administrative actions and sensitive lookups.
* **`app/rag/`** — Hybrid Retrieval-Augmented Generation Pipeline:
  * `vector_store.py`: ChromaDB connection pool, collection management, and embedding indexes.
  * `faiss_store.py`: Local dense-vector indexer using L2 distance metrics.
  * `bm25_store.py`: Lexical BM25 retrieval for precise terminology matching (ICD-10 codes).
  * `hybrid_retriever.py`: Reciprocal Rank Fusion (RRF) combiner for BM25 and Dense search matches.
  * `reranker.py`: Cross-encoder model loading to rerank search candidates by relevance score.
  * `query_preprocessor.py`: Context-aware clinical query expansion and spelling corrector.
  * `sentence_transformer.py`: Dense embeddings model pipeline.
  * `embedder.py`: High-level vector creation class.
  * `retriever.py`: Base retrieval orchestrator interface.
  * `indexer.py`: Central document chunker, checksum verification, and vector ingestion driver.
  * `context_assembler.py`: Formats retrieved RAG data into contextual markdown wrappers for the reasoning engine.
* **`app/parsers/`** — Document & Image OCR Extraction:
  * `pdf_parser.py`: PyMuPDF layout extractor to read text directly from digital lab reports.
  * `ocr_parser.py`: EasyOCR and Tesseract fallback loop for scanned image layouts.
  * `biomarker_extractor.py`: Regular expression clinical dictionaries to map parameters to reference ranges.
* **`app/core/`** — Infrastructure & Core Security:
  * `celery_app.py`: Celery instance configuration using Redis broker and result store.
  * `security.py`: Password crypt wrappers and asymmetric signing helpers.
  * `limiter.py`: In-memory and Redis-backed IP rate-limiting hooks.
  * `middleware.py`: Global API envelope wrappers and request timing loggers.
  * `constants.py`: Default clinical constants and system configuration fallback keys.
  * `exceptions.py`: Custom HTTP status exception mapping schemas.
* **`app/models/`** & **`app/db/`** — SQLAlchemy ORM Data Persistence:
  * `db/base.py`: Central ORM base metadata registry.
  * `db/session.py`: Asynchronous engine pool configurations.
  * `models/user.py`: `users`, `user_health_profiles`, and `user_refresh_tokens` maps.
  * `models/diet_med.py`: Compliance schedules (`medication_reminders`), calories (`diet_logs`), metrics, and logs.
  * `models/lab_report.py`: `lab_reports` and parsed metadata list (`lab_biomarkers`).
  * `models/symptom.py`: Detailed symptom checks and clinical diagnosis database tracking.
  * `models/conversation.py`: Chat sessions (`conversations`) and individual message logs (`messages`).
  * `models/knowledge.py`: Knowledge base ingestion records (`knowledge_documents`).
  * `models/audit.py`: Persistent database logs for actions (`audit_logs`).
* **`app/tasks/`** — Asynchronous Celery Workers:
  * `lab_report.py`: Asynchronous offloaded worker task to perform heavy document parsing/OCR, preventing gateway timeout blocks during API requests.

---

### 💾 2.2 `chroma_db/` — Vector Database Store
* **Purpose**: Local disk persistence directory for ChromaDB vector embeddings. It contains SQLite indexes, binary segment mappings, and chunk data used by the RAG search pipeline.

---

### 📊 2.3 `data/` — Dynamic System Data Storage
* **`data/indexes/`**: Houses local lexical index structures (like serialized BM25 parameters).
* **`data/uploads/`**: System media directory that stores actual patient-uploaded lab files (images and PDFs) in an encrypted structure on the local disk.

---

### 📚 2.4 `knowledge_base/` — Source Datasets for RAG Ingestion
Contains clinical source files grouped by category to feed the retrieval engine:
* **`drug_interactions/`**: Medical data listing pharmaceutical interactions and warnings.
* **`icd10_descriptions/`**: Comprehensive mapping of ICD-10 medical diagnostics classifications codes.
* **`lab_reference_ranges/`**: Clinical metrics normal ranges guidelines categorized by age, gender, and biological parameters.
* **`medical_guidelines/`**: Clinical guidelines and diagnostic workflows.

---

### 🤖 2.5 `models/` — Machine Learning Weights & Translators
* **`models/translation/`**: Stores local lightweight machine translation and language detection parameters (e.g. models used by deep-translator and spacy entities extractors).
* **`models/*.gguf`**: Local LLM binaries (such as `BioMistral-7B.Q4_K_M.gguf` or similar local models) loaded by llama-cpp-python when `USE_LOCAL_MODEL=true`.

---

### 📂 2.6 `models_cache/` — Transformers Model Cache
* **Purpose**: Cache path used by sentence-transformers to download and cache local pre-trained dense models (like `all-MiniLM-L6-v2` or local Clinical NER pipelines), ensuring offline capabilities and preventing repeated downloads.

---

### 🛠 2.7 `scripts/` — Administrative Utility Scripts
* `recreate_db.py`: Drop all tables and completely recreate tables locally matching the ORM specifications.
* `seed_knowledge_base.py`: Reads datasets inside `knowledge_base/` and vectorizes them into the RAG store.
* `create_admin.py`: Utility script to quickly instantiate an account with administrative permissions.
* `benchmark_ai.py`: Performance analysis benchmark testing for inference latencies.

---

### 🧪 2.8 `tests/` — Automated Test Suite
* **`tests/run_all_tests.py`**: Automated runner command script.
* **`tests/unit/`**: Isolated unit assertions verifying database functions, parsers, and utilities.
* **`tests/integration/`**: End-to-end routing validation tests verifying authentication, symtoms triage, lab upload flows, and chatbot interactions.
* **`tests/fixtures/`**: Pre-loaded mock profiles, sample PDF text, and authentication token mock dictionaries used by testing modules.

---

### 📁 2.9 `tmp/` — Temporary Processing Cache
* **Purpose**: Local temporary cache workspace used during PyMuPDF and OCR operations to store intermediate frames or layout components before database storage.
