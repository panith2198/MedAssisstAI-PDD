# MedAssist AI — Backend API Core

MedAssist AI is a production-grade, multilingual medical assistant platform that provides AI-powered symptom analysis, lab report interpretation, and automated medication compliance logging. 

The backend is built on **FastAPI** with **MySQL 8.0 (via XAMPP)**, leveraging **Retrieval-Augmented Generation (RAG)**, local translation and NLP models, async task workers, and real-time push notification mechanisms.

---

## 🛠 System Architecture & Stack

- **Runtime**: Python 3.11+
- **Framework**: FastAPI 0.111+ (Asynchronous Event Loop)
- **Database**: MySQL 8.0 via XAMPP (InnoDB Engine, ACID Compliance)
- **ORM & Migrations**: SQLAlchemy 2.0 (AsyncIO) + Alembic
- **Vector DB**: ChromaDB (Local persistent embeddings indexing)
- **AI Reasoning**: Mistral AI Cloud API (`mistral-small-latest` & `mistral-embed` for 1024-dim semantic embeddings)
- **Local Fallback NLP & Translation**: 
  - `sentence-transformers` (`all-MiniLM-L6-v2` 384-dim local fallback)
  - `spacy` (`en_core_web_trf` transformer NER for fast clinical entity extraction)
  - `deep-translator` & `langdetect` (Local translation mapping & locale routing)
- **Task Queue & Caching**: Celery 5.3+ & Redis 7+ (Rate-limiting, task distribution, session cache)
- **OCR Engine**: Pytesseract + EasyOCR + PyMuPDF for layout-aware parsing

---

## 🚀 Installation & Environment Setup

Follow these steps to set up and run the MedAssist AI backend on your local environment.

### 1. Database Setup (XAMPP MySQL)
1. Launch the **XAMPP Control Panel** on your Windows host.
2. Click **Start** next to **Apache** and **MySQL**.
3. Open `http://localhost/phpmyadmin` in your browser.
4. Go to **SQL** tab and create the database:
   ```sql
   CREATE DATABASE IF NOT EXISTS `medassist_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

### 2. Virtual Environment Setup
Open a terminal in the `backend/` directory:

#### **Windows (PowerShell)**
```powershell
# If execution policy blocks script runs, enable it temporarily:
Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope Process

# Activate the pre-configured environment
.venv\Scripts\Activate
```

#### **macOS / Linux**
```bash
source .venv/bin/activate
```

### 3. Install Requirements
Install all core and supporting dependencies inside the activated environment. To ensure a smooth installation and prevent version conflicts between packages, run:
```bash
pip install --upgrade pip
pip install -r requirements.txt
```

> [!TIP]
> **Avoiding Dependency Resolution Conflicts:**
> If your environment has pre-existing global packages causing backtracking or conflict errors, you can run a clean, forced installation:
> ```bash
> pip install -r requirements.txt --force-reinstall --no-cache-dir
> ```
> This forces `pip` to prioritize the exact compatible versions declared in the requirements manifest.

### 4. Configure Local Environment Variables
Create a `.env` file by copying the template:
```bash
cp .env.example .env
```
Open `.env` and fill out your variables:
- `DATABASE_URL=mysql+aiomysql://root@localhost/medassist_db` (Production DB)
- `MISTRAL_API_KEY=your_mistral_api_key_here` (Primary reasoning client)
- `REDIS_URL=redis://localhost:6379/0` (Cache, rate limits, celery broker)
- `CELERY_BROKER_URL=redis://localhost:6379/1`

### 5. Apply Database Migrations (Alembic)
Apply migrations to sync the MySQL database schema to the latest state (including the new `end_date` column for medication scheduling):
```bash
alembic upgrade head
```

---

## 💻 Running the Backend Services & Interactive CLI

To run the complete platform, start both the FastAPI server and the Celery async task workers. You can also run the interactive clinical assistant directly inside your terminal.

### 1. Recommended: Run Both Server Services Together
Ensure your local Redis server and MySQL databases are running, then run the unified startup script from the `backend/` directory:
```bash
python start.py
```
This launches a professional **developer dashboard** using `rich`:
- **Pre-flight Checks**: Live diagnostics verifying connectivity to MySQL and Redis before spawning services.
- **Process Status Panel**: Real-time display showing process PIDs, ports, database health, and queue status.
- **Dual-Pane Logs**: Side-by-side terminal logs scrolling Uvicorn (FastAPI) and Celery outputs concurrently using clean ANSI mapping.
- **Graceful Termination**: Press `Ctrl+C` to cleanly close and stop both processes simultaneously.

---

### 2. Recommended: Interactive Clinical Chat CLI
We have built a premium, terminal-based clinical interactive chat client styled after the Claude/Gemini CLI:
```bash
python chat_cli.py
```
#### CLI Features:
- **Title Banner**: A colorful gradient-based ASCII art console banner.
- **Bootstrap Mock Profile**: Auto-provisions a default clinical profile (`cli_patient@example.com`) containing sample allergies, chronic conditions, and medications so RAG/AI inference work immediately out-of-the-box.
- **Clinical Wizard**: Type `/profile` to interactively view and edit patient statistics, heights, weights, allergies, and chronic conditions.
- **Markdown Rendering**: Natively parses headers, lists, code blocks, and diagnostics from AI responses.
- **Sources Citation**: Lists all retrieved medical guidelines and interaction manuals used as sources during retrieval.
- **Console Controls**: Supports `/clear` to reset layout logs, and `/exit` or `/quit` to terminate the session safely.

---

### Alternative: Run Services Separately

If you prefer to manage execution processes individually:

#### 1. Run the FastAPI Server
Start the server in hot-reload development mode:
```bash
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```
- **API Swagger UI**: [http://localhost:8000/docs](http://localhost:8000/docs)
- **Alternative ReDoc UI**: [http://localhost:8000/redoc](http://localhost:8000/redoc)

#### 2. Run the Celery Async Worker
Ensure your Redis instance is running locally, then execute:
```bash
celery -A app.core.celery_app worker --loglevel=info -P solo
```

---

## Baseline API Load Testing

The repository includes a k6 baseline load test for the FastAPI service:

- **100 virtual users**
- **1 minute continuous duration**
- **Thresholds**: request failure rate under 5%, p95 latency under 1.5 seconds, and assertion checks above 95%

Run it locally from the repository root after the backend is available on port `8000`:
```bash
k6 run --summary-export=summary.json backend/scripts/load-test.js
node backend/scripts/parseK6Summary.js summary.json
```

Optional environment overrides:
```bash
BACKEND_URL=http://127.0.0.1:8000 \
LOAD_TEST_PATH=/health \
LOAD_TEST_VUS=100 \
LOAD_TEST_DURATION=1m \
k6 run --summary-export=summary.json backend/scripts/load-test.js
```

GitHub Actions runs the same baseline through `.github/workflows/load-test.yml`, uploads `summary.json`, and writes RPS, total requests, average/min/max/p95 response times, failure rate, and check rate into the workflow step summary.

---

## 📝 Clinical Adherence & Core Implementations

### 1. Advanced Medication Reminders (`/api/v1/diet-med/medications`)
- **Frequencies & Schedules**: Supports flexible scheduling (Daily, Weekly, Morning, Evening, etc.) alongside custom calendar **`end_date`** boundaries.
- **Automatic Daily Reset**: A state evaluation algorithm is fired on the GET route. It checks if the calendar day has changed since the reminder was last clicked (`updated_at`). If so, and the date falls before the reminder's `end_date`, `is_active` is automatically reset to `True` so patients can track their compliance daily.

### 2. Real-Time Notification Logs (`/api/v1/diet-med/notifications`)
- **Zero Dummy Data**: Features a fully DB-backed tracking log.
- **Automated Event Interceptors**: Whenever a user successfully logs:
  - **Medication reminders** (`POST /medications`)
  - **Diet entries** (`POST /diet/logs`)
  - **Health metrics** (`POST /analytics/metrics`)
  The backend interceptor automatically inserts a formatted, real-time clinical notification log into the MySQL `notification_logs` table.

---

## 📁 Repository Directory Layout

```text
backend/
├── app/
│   ├── ai/            # Mistral API Client & local fallback GGUF orchestration
│   ├── api/           # Versioned REST Controllers (v1/auth, symptoms, lab_reports, diet_med)
│   ├── core/          # JWT Security, global envelope middleware, rate-limiting, logging config
│   ├── db/            # Connection pool, Session factories, and Alembic migrations
│   ├── models/        # SQLAlchemy ORM models mapping to MySQL InnoDB tables
│   ├── parsers/       # PyMuPDF, OCR Engines (Pytesseract/EasyOCR), and biomarkers extractors
│   ├── rag/           # ChromaDB indexers and sentence-transformers retrievers
│   ├── schemas/       # Strict Pydantic input/output schemas
│   ├── services/      # Business logic (Auth, Symptoms Check, Lab Analyzer, Diet/Med Orchestrator)
│   ├── utils/         # Caching helpers and structured logger
│   └── main.py        # FastAPI app factory and envelope wrapper
├── alembic.ini        # Migration tool configuration
├── chat_cli.py        # Premium interactive terminal chat client CLI
├── requirements.txt   # Third-party Python dependencies
├── start.py           # Unified service launcher developer dashboard
└── README.md          # This documentation guide
```
