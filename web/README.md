# 🏥 MedAssist AI — Web Triage & Clinical Dashboard

The web workspace contains the clinical dashboard front-end for the MedAssist AI platform. Built with **React**, **Vite**, and **Radix UI/Shadcn UI styling**, it provides an elegant, responsive, and real-time interface for patients and clinical coordinators to interact with the underlying asynchronous FastAPI backend.

---

## 🌟 Key Features

1. **AI Symptom Checker**: 
   - Narrative input clinical analysis.
   - Intelligent triage urgency indicator alerts (`Low`, `Medium`, `High`, `Emergency`).
   - Dynamic translation overrides matching preferred language profiles.

2. **Lab Report Parser Dashboard**:
   - Drag-and-drop file upload zone (supports PDF and diagnostic images).
   - Extracted biomarker reference range layout cards.
   - Highlights out-of-range critical anomalies with RAG guideline citations.

3. **Asynchronous Clinical Chat Console**:
   - Real-time Server-Sent Events (SSE) streaming chat responses.
   - Context-aware dialogue threads mapped directly to uploaded lab reports or symptom checks.
   - Easy clearing of message logs and physical conversation thread deletions.

4. **Medications Scheduler & Compliance Checklist**:
   - Side-by-side scheduler form and reminders registry.
   - Instant daily checklist compliance logging syncing with backend hooks.

5. **Unified Consultation & Lab History Logs**:
   - Combined searchable list view of all past symptom triages and processed lab reports.
   - Advanced filters for timeframe quick ranges, log types, and calendar dates.
   - Direct physical deletions of logs confirmed through Shadcn UI `AlertDialog` prompts.

---

## 🛠 Technology Stack

* **Core**: React 18, Vite 8, React Router DOM
* **State Management**: Zustand
* **Data Fetching**: TanStack React Query (v5)
* **Styling**: Vanilla CSS custom variables system, Tailwind CSS classes
* **Components**: Radix UI Primitives, Lucide React Icons, custom Shadcn UI wrappers (e.g. `AlertDialog`)
* **Utilities**: Axios client, date-fns

---

## 📁 Workspace Directory Structure

```text
web/
├── public/                # Static assets, fonts, global icons
├── src/
│   ├── api/               # Server request client abstraction APIs (chat, labs, symptoms, etc.)
│   ├── assets/            # Embedded vector assets and images
│   ├── components/
│   │   ├── layout/        # Sidebar, topnav, and routing wrappers (ProtectedRoute)
│   │   ├── shared/        # Reusable UI widgets (ConfirmDialog, ChatBubble, FileUploadZone)
│   │   └── ui/            # Shadcn primitive design component library (alert-dialog, buttons)
│   ├── config/            # Navigation routes registry and api constants
│   ├── hooks/             # Custom React Query mutation/query hooks (useChat, useLabReports, useSymptoms)
│   ├── lib/               # Shared HTTP client instances (Axios) and SSE stream handlers
│   ├── motion/            # Animation frames and framer-motion variants
│   ├── pages/             # Major layout views (Dashboard, Chat, LabUpload, History, Settings)
│   └── store/             # Zustand global client stores (authStore, chatStore, symptomStore)
├── package.json           # Dependencies registry
└── vite.config.js         # Vite compiler pipeline configuration
```

---

## 🚀 Local Development Setup

### Prerequisites
Make sure the **MedAssist AI Backend** is running (normally on port `8000`).

### 1. Install Dependencies
Navigate to the web workspace and install Node packages:
```bash
cd web
npm install
```

### 2. Configure Environment Variables
Create a `.env` or check local constants in `src/config/constants.js`. The client is configured to route api calls to `http://localhost:8000/api/v1` by default.

### 3. Run Development Server
Start the Vite development engine:
```bash
npm run dev
```
Open [http://localhost:5173/](http://localhost:5173/) in your browser.

### 4. Build for Production
To compile and bundle assets into static distribution files:
```bash
npm run build
```
Build outputs will be emitted to the `dist/` folder.
