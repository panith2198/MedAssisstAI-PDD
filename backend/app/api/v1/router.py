from fastapi import APIRouter
from app.api.v1 import auth, users, symptoms, lab_reports, chat, knowledge, admin, diet_med

api_router = APIRouter()

api_router.include_router(auth.router, prefix="/auth", tags=["Authentication"])
api_router.include_router(users.router, prefix="/users", tags=["Users"])
api_router.include_router(symptoms.router, prefix="/symptoms", tags=["Symptom Check"])
api_router.include_router(lab_reports.router, prefix="/lab-reports", tags=["Lab Reports"])
api_router.include_router(chat.router, prefix="/chat", tags=["AI Chat"])
api_router.include_router(knowledge.router, prefix="/knowledge", tags=["RAG Ingestion & Knowledge"])
api_router.include_router(admin.router, prefix="/admin", tags=["Admin Management"])
api_router.include_router(diet_med.router, prefix="/diet-med", tags=["Diet & Medications"])
