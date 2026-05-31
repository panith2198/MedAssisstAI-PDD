from sqlalchemy import Column, BigInteger, String, Integer, Float, Date, Boolean, ForeignKey, Text
from sqlalchemy.dialects.mysql import CHAR
from sqlalchemy.orm import relationship
from app.db.base import Base, TimestampMixin

class MedicationReminder(Base, TimestampMixin):
    __tablename__ = "medication_reminders"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    medication_name = Column(String(100), nullable=False)
    dosage = Column(String(50), nullable=False)
    frequency = Column(String(50), nullable=False)
    reminder_time = Column(String(10), nullable=False) # e.g. "08:00"
    is_active = Column(Boolean, default=True, nullable=False)
    end_date = Column(Date, nullable=True)

    user = relationship("User")

class DietLog(Base, TimestampMixin):
    __tablename__ = "diet_logs"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    meal_type = Column(String(20), nullable=False) # "Breakfast", "Lunch", "Dinner", "Snack", "Water"
    food_name = Column(String(100), nullable=False)
    calories = Column(Integer, default=0, nullable=False)
    water_ml = Column(Integer, default=0, nullable=False)
    log_date = Column(Date, nullable=False)

    user = relationship("User")

class HealthMetricLog(Base, TimestampMixin):
    __tablename__ = "health_metric_logs"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    metric_name = Column(String(50), nullable=False) # "Weight", "Blood Sugar", "BP_Systolic", "BP_Diastolic"
    metric_value = Column(Float, nullable=False)
    log_date = Column(Date, nullable=False)

    user = relationship("User")

class NotificationLog(Base, TimestampMixin):
    __tablename__ = "notification_logs"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    uuid = Column(CHAR(36), unique=True, index=True, nullable=False)
    user_id = Column(BigInteger, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    title = Column(String(100), nullable=False)
    message = Column(Text, nullable=False)
    is_read = Column(Boolean, default=False, nullable=False)

    user = relationship("User")
