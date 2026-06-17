# 🏥 MedAssist AI — Production-Grade Multilingual Medical Assistant Platform

MedAssist AI is a complete, production-grade native Android and asynchronous backend platform that leverages state-of-the-art AI reasoning, Retrieval-Augmented Generation (RAG), and local Natural Language Processing (NLP) models to deliver symptom analysis, lab report translation/parsing, and medication compliance orchestration.

The project is architected as a decoupled system featuring a **Clean Architecture native Android client** and a **high-throughput FastAPI backend** powered by MySQL, Redis, Celery, and ChromaDB.

---

## 🏗 System Architecture & Workflows

```mermaid
graph TD
    subgraph Client ["Native Android Client (Jetpack Compose)"]
        UI[UI Screens: Auth, Symptoms, Lab, Meds] <--> VM[ViewModels]
        VM <--> Domain[Domain Layer: Use Cases & Interfaces]
        Domain <--> Data[Data Layer: Retrofit, Room, SharedPrefs]
        Alarm[AlarmManager Scheduler] -.->|30m Advance Wake| Notify[Local Push Notifications]
    end

    subgraph Infrastructure ["Containerized Infrastructure (Docker Compose)"]
        API[FastAPI Web Server] <--> DB[(MySQL 8.0 InnoDB)]
        API <--> Redis[(Redis 7.0 Cache & Queue)]
        Worker[Celery Task Worker] <--> Redis
        Worker <--> DB
        API <--> Chroma[(Chroma Vector DB)]
        Worker <--> OCR[OCR Engine: Tesseract / EasyOCR]
    end

    Data <-->|REST API + ApiResponse Envelope| API
    API <-->|AI Reasoning RAG| Mistral[Mistral AI Cloud API]
    API <-->|Local NLP Fallback| BioMistral[Local BioMistral GGUF via llama.cpp]
```

---

## 🌟 Key Features

1. **AI-Powered Symptom Checking & Triage**: Dynamic symptom checking with multilingual translation fallbacks, clinical entities extraction, and urgency level triage.
2. **Deep Lab Report Parsing (OCR + AI)**: Layman translation and clinical biomarker extraction using PyMuPDF, EasyOCR, and PyTesseract with automatic tracking metrics.
3. **Advanced Medication Reminders & Compliance Logging**: Complete CRUD reminders featuring automatic daily resets, calendar boundary constraints (`end_date`), and automated notification interceptors.
4. **Local Push Notifications (30-Minute Alarm Scheduler)**: Background device notifications triggered exactly 30 minutes in advance of scheduled intake using native Android `AlarmManager` broadcasts.
5. **Robust Task Queueing & Real-Time Logs**: Asynchronous processing queue utilizing Celery and Redis to handle OCR workloads without blocking HTTP threads.

---

## 📁 Repository Directory Layout

```text
MedAssistAi/
├── backend/               # FastAPI Backend Core (Python 3.11)
│   ├── app/               # Application packages (API, Core, RAG, Models, Services)
│   ├── scripts/           # Administrative and seeding utility scripts
│   ├── Dockerfile         # Multi-stage production container manifest
│   ├── Makefile           # Task automation orchestrator
│   ├── requirements.txt   # Third-party Python dependencies
│   └── README.md          # Backend detailed system guide
├── frontend/              # Android Client Application (Kotlin 2.2.10)
│   ├── app/               # Presentation, Domain, Data clean architecture layers
│   ├── gradlew            # Gradle wrapper executable
│   └── README.md          # Android detailed developer guide
├── web/                   # Web Client Dashboard (React 18 + Vite)
│   ├── src/               # React pages, stores, hooks, and api clients
│   └── README.md          # Web dashboard detailed developer guide
├── database/              # Schema Definition files
│   └── schema.sql         # InnoDB MySQL database schema definition
├── docker-compose.yml     # High-level full stack Docker orchestration
└── README.md              # Root guide (This documentation)
```

---

## 🚀 Quick Start (Single-Command Docker Orchestration)

To spin up the entire backend stack including the FastAPI web server, MySQL 8.0 database, Redis caching broker, and Celery asynchronous task worker, follow these steps:

### 1. Configure Local Environment Variables
Create a `.env` file inside the `backend/` directory from the template:
```bash
cp backend/.env.example backend/.env
```
Provide your `MISTRAL_API_KEY` and any local overrides.

### 2. Launch the Stack
From the workspace root directory containing `docker-compose.yml`, run:
```bash
docker compose up -d --build
```
This automatically compiles the backend code, initializes the MySQL schema, starts the database server, launches the Redis instance, and starts both FastAPI and Celery.

* **API Swagger Documentation**: [http://localhost:8000/docs](http://localhost:8000/docs)
* **MySQL Database**: Exposed locally at port `3306`

To shut down the entire active stack, run:
```bash
docker compose down
```

---

## 📖 Sub-Component Documentation

For in-depth developer guides, configuration specifications, and local running guidelines, refer to the individual component manuals:

* 🛡️ **[Backend API Core README](file:///e:/MedAssistAi/backend/README.md)**: Deep dive into the RAG vector engine, FastAPI controllers, Celery workers, and database configuration.
* 💻 **[Web Client Dashboard README](file:///e:/MedAssistAi/web/README.md)**: Specifications for building, configuring, and running the React / Vite clinical dashboard.
* 📱 **[Android Client README](file:///e:/MedAssistAi/frontend/README.md)**: Specifications for building, testing, and running the native Kotlin / Jetpack Compose application, including mock server network setups.

