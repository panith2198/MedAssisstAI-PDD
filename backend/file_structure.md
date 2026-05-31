# 📁 MedAssist AI Backend Directory & Architecture Map

This document outlines the detailed file structure, package dependencies, and architectural modularity of the MedAssist AI Backend Core.

---

## 🏛 High-Level Architecture Overview

The backend uses a service-oriented, clean layered architecture built on **FastAPI**:

```text
       [ Clients (Android Retrofit / Swagger) ]
                         │
                         ▼
        [ API Layer: Controllers & Routers ] (app/api/)
                         │
                         ▼
      [ Services Layer: Core Business Logic ] (app/services/)
          │              │               │
          ▼              ▼               ▼
    [ AI & RAG ]     [ Parsers ]    [ Async Tasks ]
    (app/ai, rag/)  (app/parsers/)  (app/tasks/)
          │              │               │
          └──────────────┼───────────────┘
                         ▼
             [ Data / DB Persistence ] (app/models/, db/)
```

---

## 📂 Core Package Structure (`backend/app/`)

### 1. `app/api/v1/` — REST Controllers & Routers
Exposes versioned HTTP resources and handles strict request validation (Pydantic validation layers):
* `auth.py`: Token generation, OAuth2 schemes, credential verification, and refresh handlers.
* `chat.py`: Clinical dialog agent endpoints and patient session interactions.
* `diet_med.py`: Medication CRUD reminders, automated logs reset, food logging, and clinical dietary rules.
* `knowledge.py`: Direct ingestion, vectorization trigger, and document management.
* `lab_reports.py`: Multipart PDF/Image report upload, parsing pipelines, and biomarker timelines.
* `symptoms.py`: Symptom extraction, diagnosis generation, and triage recommendations.
* `users.py`: Profile retrievals, preferences update, and demographic updates.
* `router.py`: Central routing registry mapping sub-routers into the central API path.

### 2. `app/services/` — Business Orchestration
Contains decoupled clinical calculators, service abstractions, and analytical orchestrators:
* `auth_service.py`: Password hashing, JWT token signature, validation, and token revocation logic.
* `chat_service.py`: Multi-turn conversational memory, clinical context formatting, and GGUF fallback bindings.
* `lab_report_service.py`: OCR trigger, key-value extraction matching, normal range classifications, and timelines.
* `symptom_service.py`: Clinical entity extraction (NER), triage urgency calculations, and emergency triggers.
* `translation_service.py`: Automatic locale detection and translation loops mapping back to English before parsing.
* `notification_service.py`: Interceptor database triggers to append patient compliance logs.

### 3. `app/rag/` — Hybrid Retrieval-Augmented Generation Pipeline
Responsible for semantic indexing, vector databases, and lexical/dense search algorithms:
* `vector_store.py`: ChromaDB connection pool, collection management, and embedding indexes.
* `faiss_store.py`: Local dense-vector indexer using L2 distance metrics.
* `bm25_store.py`: Lexical BM25 retrieval for precise terminology matching (ICD-10 codes).
* `hybrid_retriever.py`: Reciprocal Rank Fusion (RRF) combiner for BM25 and Dense search matches.
* `reranker.py`: Cross-encoder model loading to rerank search candidates by relevance score.
* `query_preprocessor.py`: Context-aware clinical query expansion and spelling corrector.

### 4. `app/parsers/` — Document & Image OCR Extraction
Underlying engine for layout-aware document reading:
* `pdf_parser.py`: PyMuPDF layout extractor to read text directly from digital lab reports.
* `ocr_parser.py`: EasyOCR and Tesseract fallback loop for scanned image layouts.
* `biomarker_extractor.py`: Regular expression clinical dictionaries to map parameters to reference ranges.

### 5. `app/core/` — Infrastructure & Core Security
* `celery_app.py`: Celery instance configuration using Redis broker and result store.
* `security.py`: Password crypt wrappers and asymmetric signing helpers.
* `limiter.py`: In-memory and Redis-backed IP rate-limiting hooks.

### 6. `app/models/` & `app/db/` — SQLAlchemy ORM Data Persistence
* `models/user.py`: `users`, `user_health_profiles`, and `user_refresh_tokens` InnoDB maps.
* `models/diet_med.py`: Compliance schedules (`medication_reminders`), calories (`diet_logs`), metrics, and logs.
* `models/lab_report.py`: `lab_reports` and parsed metadata list (`lab_biomarkers`).
* `db/base.py`: Central ORM base metadata registry.

### 7. `app/tasks/` — Asynchronous Celery Workers
* `lab_report.py`: Asynchronous offloaded worker task to perform heavy document parsing/OCR, preventing gateway timeout blocks during API requests.

---

## 🔧 Administrative Root Files (`backend/`)

* `Dockerfile`: Production-grade multi-stage container file optimized with apt-level OCR systems.
* `Makefile`: Single-entrypoint developer CLI automation (`make run`, `make migrate`, `make docker-up`).
* `start.py`: Parallel multi-process thread manager launching FastAPI (Uvicorn) and Celery workers concurrently.
* `requirements.txt`: Curated, version-locked lists of third-party libraries.
* `alembic.ini`: Database schema migration version settings file.
* `.env` / `.env.example`: Environmental key-value configurations.
