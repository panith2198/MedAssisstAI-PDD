# Import all models to ensure declarative base registers them
from app.db.base import Base
from app.models.user import User, UserHealthProfile, UserRefreshToken
from app.models.symptom import SymptomCheck
from app.models.lab_report import LabReport, LabBiomarker
from app.models.conversation import Conversation, Message
from app.models.knowledge import KnowledgeDocument
from app.models.audit import AuditLog
from app.models.prompt_template import PromptTemplate
from app.models.diet_med import MedicationReminder, DietLog, HealthMetricLog, NotificationLog
