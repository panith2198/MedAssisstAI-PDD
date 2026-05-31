import uuid
import json
from datetime import date
from typing import List, Optional
from fastapi import APIRouter, Depends, Query, status, HTTPException
from pydantic import BaseModel
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from app.dependencies import get_current_user, get_db
from app.models.user import User, UserHealthProfile
from app.models.diet_med import MedicationReminder, DietLog, HealthMetricLog, NotificationLog
from app.services.audit_service import AuditService
from app.ai.engine import ai_engine

router = APIRouter()

# --- Pydantic Schemas ---

class MedicationReminderCreate(BaseModel):
    medication_name: str
    dosage: str
    frequency: str
    reminder_time: str
    end_date: Optional[str] = None  # Format: YYYY-MM-DD

class MedicationReminderResponse(BaseModel):
    uuid: str
    medication_name: str
    dosage: str
    frequency: str
    reminder_time: str
    is_active: bool
    end_date: Optional[date] = None

    class Config:
        orm_mode = True

class DietLogCreate(BaseModel):
    meal_type: str = "Water"  # "Breakfast", "Lunch", "Dinner", "Snack", "Water"
    food_name: str
    calories: int
    water_ml: int

class DietLogResponse(BaseModel):
    uuid: str
    meal_type: str
    food_name: str
    calories: int
    water_ml: int
    log_date: date

    class Config:
        orm_mode = True

class DietSuggestionResponse(BaseModel):
    recommended_foods: List[str]
    avoid_foods: List[str]
    advice: str

class HealthMetricCreate(BaseModel):
    metric_name: str  # "Weight", "Blood Sugar", "BP_Systolic", "BP_Diastolic"
    metric_value: float

class HealthMetricResponse(BaseModel):
    uuid: str
    metric_name: str
    metric_value: float
    log_date: date

    class Config:
        orm_mode = True

class NotificationResponse(BaseModel):
    uuid: str
    title: str
    message: str
    is_read: bool

    class Config:
        orm_mode = True

# --- API Endpoints ---

# 1. Medications Reminders CRUD
@router.post("/medications", response_model=MedicationReminderResponse, status_code=status.HTTP_201_CREATED)
async def create_medication_reminder(
    request: MedicationReminderCreate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    parsed_end_date = None
    if request.end_date:
        try:
            from datetime import datetime
            parsed_end_date = datetime.strptime(request.end_date, "%Y-%m-%d").date()
        except Exception:
            pass

    med = MedicationReminder(
        uuid=str(uuid.uuid4()),
        user_id=current_user.id,
        medication_name=request.medication_name,
        dosage=request.dosage,
        frequency=request.frequency,
        reminder_time=request.reminder_time,
        is_active=True,
        end_date=parsed_end_date
    )
    db.add(med)

    # Real notification log automatic insertion
    notif = NotificationLog(
        uuid=str(uuid.uuid4()),
        user_id=current_user.id,
        title="Medication Scheduled",
        message=f"Reminder created for {request.medication_name} ({request.dosage}) to be taken {request.frequency} at {request.reminder_time}.",
        is_read=False
    )
    db.add(notif)

    await db.commit()
    await db.refresh(med)
    return med

@router.get("/medications", response_model=List[MedicationReminderResponse])
async def get_medication_reminders(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    query = select(MedicationReminder).where(MedicationReminder.user_id == current_user.id)
    res = await db.execute(query)
    reminders = res.scalars().all()

    # Automatic Daily Reset Logic
    today = date.today()
    updated_any = False
    for med in reminders:
        if med.updated_at and med.updated_at.date() < today:
            if not med.is_active:
                if med.end_date is None or today <= med.end_date:
                    med.is_active = True
                    updated_any = True
    if updated_any:
        await db.commit()
        res = await db.execute(query)
        reminders = res.scalars().all()

    return reminders

@router.put("/medications/{med_uuid}/toggle", response_model=MedicationReminderResponse)
async def toggle_medication_reminder(
    med_uuid: str,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    query = select(MedicationReminder).where(
        MedicationReminder.user_id == current_user.id,
        MedicationReminder.uuid == med_uuid
    )
    res = await db.execute(query)
    med = res.scalar_one_or_none()
    if not med:
        raise HTTPException(status_code=404, detail="Medication reminder not found")
    med.is_active = not med.is_active
    await db.commit()
    await db.refresh(med)
    return med

# 2. Diet Logs API
@router.post("/diet/logs", response_model=DietLogResponse, status_code=status.HTTP_201_CREATED)
async def create_diet_log(
    request: DietLogCreate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    diet = DietLog(
        uuid=str(uuid.uuid4()),
        user_id=current_user.id,
        meal_type=request.meal_type,
        food_name=request.food_name,
        calories=request.calories,
        water_ml=request.water_ml,
        log_date=date.today()
    )
    db.add(diet)

    # Real notification log automatic insertion
    notif = NotificationLog(
        uuid=str(uuid.uuid4()),
        user_id=current_user.id,
        title="Diet Tracker Updated",
        message=f"Logged {request.meal_type}: {request.food_name} ({request.calories} kcal, {request.water_ml} ml).",
        is_read=False
    )
    db.add(notif)

    await db.commit()
    await db.refresh(diet)
    return diet

@router.get("/diet/logs", response_model=List[DietLogResponse])
async def get_diet_logs(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    query = select(DietLog).where(DietLog.user_id == current_user.id)
    res = await db.execute(query)
    return res.scalars().all()

# 3. Diet Suggestions API (Clinical guideline mappings using Mistral AI)
@router.get("/diet/suggestions", response_model=DietSuggestionResponse)
async def get_diet_suggestions(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    # Fetch active user profile allergies/chronic conditions
    query = select(UserHealthProfile).where(UserHealthProfile.user_id == current_user.id)
    res = await db.execute(query)
    profile = res.scalar_one_or_none()

    # Rule-based Clinical Fallback Defaults
    rec_foods = ["Green leafy vegetables", "Berries", "Whole grains", "Lean poultry", "Nuts & Seeds"]
    avoid_foods = ["Processed sugar", "Trans fats", "High sodium foods", "Refined flour", "Alcohol"]
    advice = "Maintain dynamic physical activity and log meals consistently."

    if profile:
        raw_conditions = profile.chronic_conditions
        if isinstance(raw_conditions, str):
            try:
                raw_conditions = json.loads(raw_conditions)
            except Exception:
                raw_conditions = []
        conditions = [str(c).lower() for c in (raw_conditions or []) if c]

        raw_allergies = profile.allergies
        if isinstance(raw_allergies, str):
            try:
                raw_allergies = json.loads(raw_allergies)
            except Exception:
                raw_allergies = []
        allergies = [str(a).lower() for a in (raw_allergies or []) if a]

        if "diabetes" in conditions:
            avoid_foods.extend(["High glycemic foods", "White rice", "Soda & juices"])
            rec_foods.extend(["Bitter melon", "Cinnamon", "Legumes", "Avocado"])
            advice = "Tailored for low glycemic load to keep blood sugar spikes in check."
        if "hypertension" in conditions or "high blood pressure" in conditions:
            avoid_foods.extend(["Canned soups", "Pickles", "Excess Table Salt"])
            rec_foods.extend(["Banana (Potassium rich)", "Garlic", "Beetroots"])
            advice = "Sodium restriction and DASH diet recommendations are active."
        if "peanut" in allergies:
            avoid_foods.append("Peanuts & Peanut Butter")
        if "milk" in allergies or "dairy" in allergies:
            avoid_foods.append("Cow Milk & Cheese")

    # Try Mistral AI dynamic generation
    try:
        profile_info = f"Gender: {current_user.gender or 'Unspecified'}, DOB: {current_user.date_of_birth or 'Unspecified'}"
        if profile:
            profile_info += f", Height: {profile.height_cm}cm, Weight: {profile.weight_kg}kg"
            profile_info += f", Chronic Conditions: {', '.join(profile.chronic_conditions or [])}"
            profile_info += f", Allergies: {', '.join(profile.allergies or [])}"

        system_prompt = (
            "You are an expert clinical dietitian assistant. Based on the patient's health profile, "
            "generate a JSON object with three fields:\n"
            "1. 'recommended_foods': list of foods specifically recommended for their conditions/allergies.\n"
            "2. 'avoid_foods': list of foods to strictly avoid or limit due to allergies or conditions.\n"
            "3. 'advice': 1-2 sentences of professional clinical dietary encouragement.\n"
            "Ensure the output format is strictly JSON."
        )
        user_prompt = f"Patient Health Profile: {profile_info}"

        messages = [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt}
        ]

        response_content, _ = await ai_engine.generate_chat(messages, max_tokens=1024)
        parsed_json = json.loads(response_content)
        
        # Validate keys
        if "recommended_foods" in parsed_json and "avoid_foods" in parsed_json and "advice" in parsed_json:
            return DietSuggestionResponse(
                recommended_foods=list(set(parsed_json["recommended_foods"])),
                avoid_foods=list(set(parsed_json["avoid_foods"])),
                advice=parsed_json["advice"]
            )
    except Exception as e:
        # Fall back gracefully to high-quality clinical rules on error
        pass

    return DietSuggestionResponse(
        recommended_foods=list(set(rec_foods)),
        avoid_foods=list(set(avoid_foods)),
        advice=advice
    )

# 4. Analytics Logging & Fetch
@router.post("/analytics/metrics", response_model=HealthMetricResponse, status_code=status.HTTP_201_CREATED)
async def create_health_metric(
    request: HealthMetricCreate,
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    metric = HealthMetricLog(
        uuid=str(uuid.uuid4()),
        user_id=current_user.id,
        metric_name=request.metric_name,
        metric_value=request.metric_value,
        log_date=date.today()
    )
    db.add(metric)

    # Real notification log automatic insertion
    notif = NotificationLog(
        uuid=str(uuid.uuid4()),
        user_id=current_user.id,
        title="Analytics Updated",
        message=f"Logged metric {request.metric_name}: {request.metric_value}.",
        is_read=False
    )
    db.add(notif)

    await db.commit()
    await db.refresh(metric)
    return metric

@router.get("/analytics/metrics", response_model=List[HealthMetricResponse])
async def get_health_metrics(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    query = select(HealthMetricLog).where(HealthMetricLog.user_id == current_user.id).order_by(HealthMetricLog.id.asc())
    res = await db.execute(query)
    return res.scalars().all()

# 5. Notifications alerts logging
@router.get("/notifications", response_model=List[NotificationResponse])
async def get_notifications(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    query = select(NotificationLog).where(NotificationLog.user_id == current_user.id)
    res = await db.execute(query)
    return res.scalars().all()

@router.put("/notifications/read")
async def mark_notifications_as_read(
    current_user: User = Depends(get_current_user),
    db: AsyncSession = Depends(get_db)
):
    query = select(NotificationLog).where(
        NotificationLog.user_id == current_user.id,
        NotificationLog.is_read == False
    )
    res = await db.execute(query)
    unread_logs = res.scalars().all()
    for log in unread_logs:
        log.is_read = True
    await db.commit()
    return {"message": "All notifications marked as read"}
