# 📁 MedAssist AI Complete Repository Directory & Architectural Mapping

This document provides a comprehensive blueprint of the entire **MedAssist AI** repository, mapping out both the **FastAPI Asynchronous Backend Core** and the **Clean Architecture Jetpack Compose Android Client**.

---

## 🏛 Overall Workspace Repository Layout

```text
MedAssistAi/
├── backend/               # FastAPI Asynchronous Service Stack (Python 3.11)
├── frontend/              # Native Clean Architecture Client App (Kotlin / Jetpack Compose)
├── database/              # Schema blueprints and initialization files
├── docker-compose.yml     # Container orchestration stack mapping
└── file_structure.md      # Global directory map (This document)
```

---

## 💻 1. Asynchronous Backend Core (`backend/`)

The backend is structured as a decoupled service-oriented system:

```text
backend/
├── app/                   # Core application codebase
│   ├── ai/                # Mistral reasoning engine and GGUF local model execution
│   ├── api/               # Versioned REST controllers (v1 routes)
│   ├── core/              # JWT security, celery_app instance, exception schemas
│   ├── db/                # Alembic migrations database models base configurations
│   ├── dependencies.py    # FastAPI injection tokens (Auth tokens, DB session handlers)
│   ├── models/            # SQLAlchemy ORM declarations (mapped to MySQL database tables)
│   ├── parsers/           # Layout parsers and EasyOCR/Tesseract engine drivers
│   ├── rag/               # Hybrid BM25 & FAISS retriever, cross-encoder rerankers
│   ├── schemas/           # Pydantic JSON schema specifications
│   ├── services/          # Decoupled business logic engines
│   ├── tasks/             # Offloaded async celery workers
│   ├── utils/             # IP rate limiting metrics and structured JSON loggers
│   └── main.py            # FastAPI central application entry point
├── scripts/               # DB administrative seeding scripts
├── Dockerfile             # Production-grade multi-stage container configuration
├── Makefile               # CLI automation scripts (make run, migrate, docker-up)
├── start.py               # Unified FastAPI/Celery developer server dashboard
├── alembic.ini            # alembic migration path configuration
├── chat_cli.py            # Interactive clinical AI assistant console CLI
├── requirements.txt       # Production pinned python packages
└── file_structure.md      # Backend-specific directory map
```

---

## 📱 2. Clean Architecture Android Client (`frontend/`)

The mobile client is built strictly around Android **Clean Architecture** patterns, separating the codebase into three main layers (**Data**, **Domain**, and **Presentation**):

```text
frontend/
├── app/
│   ├── src/main/java/com/medassist/ai/
│   │   ├── MainActivity.kt        # App activity viewport launch frame
│   │   ├── MedAssistApp.kt        # Dagger Hilt application initialization base
│   │   ├── di/                    # Dependency Injection (Hilt modules)
│   │   │   ├── DatabaseModule.kt  # Local SQLite Room database injector
│   │   │   └── NetworkModule.kt   # Retrofit base API client configuration
│   │   ├── data/                  # DATA LAYER (Local cache & remote web services)
│   │   │   ├── local/             # Room Database, DAOs, and Shared Preferences
│   │   │   ├── remote/            # Retrofit REST interfaces for backend endpoints
│   │   │   └── repository/        # Repository implementations coordinating data sources
│   │   ├── domain/                # DOMAIN LAYER (Clinical models, rules & use cases)
│   │   │   ├── model/             # Pure Kotlin data classes (User, LabReport, Reminder)
│   │   │   ├── repository/        # Domain repository interfaces (implemented in Data)
│   │   │   └── usecase/           # Isolated business logic use-cases (e.g. LoginUseCase)
│   │   └── presentation/          # PRESENTATION LAYER (Jetpack Compose UI)
│   │       ├── auth/              # Login, Registration, and Password check frames
│   │       ├── onboarding/        # Feature walk tutorials
│   │       ├── splash/            # Animated entry screen
│   │       ├── home/              # Main control dashboard
│   │       ├── symptom/           # Symptom dialog logging and diagnostic triage cards
│   │       ├── chat/              # Clinical assistant AI agent chat window
│   │       ├── labreport/         # Document uploads and biomarker timelines
│   │       ├── diet/              # Water and calorie logging
│   │       ├── medication/        # TimePicker medication schedule dialogs
│   │       ├── notification/      # DB-backed real-time clinical notification feeds
│   │       ├── profile/           # Patient allergy and demographic editing cards
│   │       ├── components/        # Reusable custom Jetpack Compose UI blocks
│   │       ├── theme/             # HSL-curated dark/light theme systems (Color, Shape, Type)
│   │       └── util/              # Exact AlarmManager receivers and notification channels
│   ├── src/main/res/              # Android XML system resource configurations
│   │   ├── anim/                  # UI animations (bounces, fades, recordings)
│   │   ├── drawable/              # SVG vectors, logos, and urgency level indicators
│   │   ├── font/                  # Premium modern Typography (Inter family)
│   │   ├── raw/                   # Clinical onboarding and error Lottie JSON anims
│   │   └── values/                # Internationalized string localizations (AR, DE, ES, FR, HI, TE)
│   ├── src/main/AndroidManifest.xml # Permissions (alarms, cameras, internet) and Broadcasts
│   └── build.gradle.kts           # Gradle dependencies script
├── gradlew                        # Android local compilation wrapper script
├── settings.gradle.kts            # Project settings structure mapping
└── README.md                      # Client execution specifications
```

---

## 🗃 3. Database Schema Blueprint (`database/`)

* `schema.sql`: Contains the complete, structured MySQL 8.0 InnoDB blueprint containing exact constraint definitions, comment fields, cascade parameters, and unique indices matching the backend models.
