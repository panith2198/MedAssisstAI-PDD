import os
import sys
import asyncio
from datetime import date

# Ensure backend root is in sys.path
sys.path.append(os.path.dirname(os.path.abspath(__file__)))

import app.patch_platform

from rich.console import Console
from rich.panel import Panel
from rich.text import Text
from rich.markdown import Markdown
from rich.table import Table
from rich.align import Align
from rich.status import Status
from rich.prompt import Prompt, Confirm
from rich.box import ROUNDED, DOUBLE
from rich.theme import Theme

# Set custom theme for clinical aesthetics
custom_theme = Theme({
    "info": "dim cyan",
    "warning": "bold yellow",
    "danger": "bold red",
    "success": "bold green",
    "primary": "bold magenta",
    "user": "bold green",
    "ai": "bold cyan",
})
console = Console(theme=custom_theme)

# Backend Import Validation
try:
    from app.db.session import AsyncSessionLocal
    from sqlalchemy.future import select
    from sqlalchemy import text
    from app.models.user import User, UserHealthProfile
    from app.models.conversation import Conversation
    from app.schemas.user import UserHealthProfileUpdate
    from app.config import settings
    HAS_BACKEND = True
except ImportError as e:
    HAS_BACKEND = False
    BACKEND_ERROR = str(e)

CLI_EMAIL = "cli_patient@example.com"

def get_banner():
    banner_text = (
        "[bold cyan]"
        "  __  __          _    _                _     _        _     ___ \n"
        " |  \\/  |  ___ __| |  / \\   ___ ___ (_) __| |_  __ _  / \\   |_ _|\n"
        " | |\\/| | / _ \\ _` | / _ \\ / __/ __|| |/ __| __|/ _` |/ _ \\   | | \n"
        " | |  | ||  __/ (_| |/ ___ \\\\__ \\__ \\| |\\__ \\ |_| (_| / ___ \\  | | \n"
        " |_|  |_| \\___|\\__,_/_/   \\_\\___/___/|_||___/\\__|\\__,_/_/   \\_\\___|\n"
        "[/bold cyan]\n"
        "[bold magenta]            Interactive Clinical AI Assistant Console[/bold magenta]"
    )
    return Panel(Align.center(banner_text), border_style="cyan", box=DOUBLE)

async def get_or_create_cli_user(db) -> User:
    """Finds or creates a default patient profile for CLI interactive testing."""
    query = select(User).where(User.email == CLI_EMAIL)
    res = await db.execute(query)
    user = res.scalar_one_or_none()
    
    if not user:
        # Create default patient
        from app.core.security import get_password_hash
        import uuid
        
        user = User(
            uuid=str(uuid.uuid4()),
            email=CLI_EMAIL,
            hashed_password=get_password_hash("CLI_patient_pass123!"),
            full_name="CLI Diagnostic Patient",
            phone="+919999999999",
            date_of_birth=date(1988, 5, 12),
            gender="M",
            preferred_lang="en",
            is_active=True,
            is_verified=True
        )
        db.add(user)
        await db.flush()
        
        # Add basic clinical profile details
        profile = UserHealthProfile(
            user_id=user.id,
            height_cm=175.5,
            weight_kg=78.2,
            blood_group="O+",
            allergies=["Penicillin", "Peanuts"],
            chronic_conditions=["Stage 1 Hypertension"],
            current_medications=["Lisinopril 10mg"],
            family_history={"diabetes": "Father"}
        )
        db.add(profile)
        await db.commit()
        await db.refresh(user)
        
    return user

def display_user_profile(user: User):
    """Renders a beautiful table summarizing the loaded patient profile."""
    profile = user.health_profile
    table = Table(title="Patient Medical Profile Telemetry", border_style="magenta", box=ROUNDED, expand=True)
    table.add_column("Property", style="cyan")
    table.add_column("Value", style="yellow")
    
    table.add_row("Full Name", user.full_name)
    table.add_row("Email / Identifier", user.email)
    table.add_row("Demographics", f"Gender: {user.gender} | DOB: {user.date_of_birth}")
    
    if profile:
        table.add_row("Height / Weight", f"{profile.height_cm} cm / {profile.weight_kg} kg (Blood Group: {profile.blood_group})")
        table.add_row("Allergies", ", ".join(profile.allergies) if profile.allergies else "None")
        table.add_row("Chronic Conditions", ", ".join(profile.chronic_conditions) if profile.chronic_conditions else "None")
        table.add_row("Active Medications", ", ".join(profile.current_medications) if profile.current_medications else "None")
    else:
        table.add_row("Clinical Profile", "Not Configured")
        
    console.print(table)

async def edit_profile_flow(db, user: User):
    """Interactive loop to update the patient clinical profile parameters."""
    from app.services.user_service import UserService
    
    profile = user.health_profile
    if not profile:
        console.print("[danger]Profile not initialized. Creating placeholder...[/]")
        profile = await UserService.update_health_profile(db, user, UserHealthProfileUpdate())
        
    console.print(Panel("[bold yellow]Clinical Profile Editing Wizard[/]\nType new values or press Enter to retain current settings.", border_style="yellow"))
    
    # 1. Basic Stats
    height = Prompt.ask("Height (cm)", default=str(profile.height_cm or 170.0))
    weight = Prompt.ask("Weight (kg)", default=str(profile.weight_kg or 70.0))
    blood = Prompt.ask("Blood Group", default=profile.blood_group or "O+")
    
    # 2. Lists (comma-separated inputs)
    allergies_str = Prompt.ask("Allergies (comma-separated)", default=", ".join(profile.allergies))
    conditions_str = Prompt.ask("Chronic Conditions (comma-separated)", default=", ".join(profile.chronic_conditions))
    meds_str = Prompt.ask("Current Medications (comma-separated)", default=", ".join(profile.current_medications))
    
    # Parse arrays
    allergies = [a.strip() for a in allergies_str.split(",") if a.strip()]
    conditions = [c.strip() for c in conditions_str.split(",") if c.strip()]
    meds = [m.strip() for m in meds_str.split(",") if m.strip()]
    
    try:
        update_data = UserHealthProfileUpdate(
            height_cm=float(height),
            weight_kg=float(weight),
            blood_group=blood,
            allergies=allergies,
            chronic_conditions=conditions,
            current_medications=meds
        )
        
        await UserService.update_health_profile(db, user, update_data)
        console.print("[success]✔ Health profile updated successfully![/]\n")
        display_user_profile(user)
    except Exception as e:
        console.print(f"[danger]Failed to save profile modifications:[/] {str(e)}\n")

async def chat_loop():
    # Pre-checks
    if not HAS_BACKEND:
        console.print(Panel(f"[bold red]Critical Backend Import Failure[/]\n{BACKEND_ERROR}\nEnsure you run this inside the correct venv or backend workspace context.", border_style="red"))
        return

    os.system('cls' if os.name == 'nt' else 'clear')
    console.print(get_banner())
    console.print()

    # Load DB Session & Patient
    db = AsyncSessionLocal()
    
    with Status("[bold yellow]Initializing secure database connection...", console=console) as status:
        try:
            # Check DB ping
            await db.execute(text("SELECT 1"))
            status.update("[bold yellow]Loading clinical patient session...")
            user = await get_or_create_cli_user(db)
            # Fetch eagerly
            from app.services.user_service import UserService
            user = await UserService.get_by_id(db, user.id)
        except Exception as conn_err:
            console.print(Panel(f"[bold red]Failed to establish DB connection:[/] {str(conn_err)}\nMake sure MySQL/XAMPP database is started and migrations are applied.", border_style="red"))
            await db.close()
            return
            
    display_user_profile(user)
    
    console.print("\n[bold cyan]Prompt Tips:[/]")
    console.print("  Type your medical query or symptoms to consult the assistant.")
    console.print("  [bold yellow]/profile[/] - Update your active medical conditions/allergies.")
    console.print("  [bold yellow]/clear[/]   - Clear terminal logs.")
    console.print("  [bold yellow]/exit[/]    - Terminate conversation session.\n")

    # Set up chat conversation session
    import uuid
    conversation_uuid = str(uuid.uuid4())
    query = select(Conversation).where(Conversation.uuid == conversation_uuid)
    
    # Auto-initialize general conversation in backend
    conversation = Conversation(
        uuid=conversation_uuid,
        user_id=user.id,
        title="CLI General Chat",
        context_type="general",
        reference_id=None,
        message_count=0,
        is_archived=False
    )
    db.add(conversation)
    await db.commit()
    await db.refresh(conversation)

    try:
        while True:
            # User input prompt
            user_input = console.input("[user]❱ Patient:[/user] ").strip()
            
            if not user_input:
                continue
                
            # Commands Parsing
            if user_input.lower() in ("/exit", "/quit", "exit", "quit"):
                console.print("[info]Closing clinical assistant session. Stay healthy![/]")
                break
            elif user_input.lower() == "/clear":
                os.system('cls' if os.name == 'nt' else 'clear')
                console.print(get_banner())
                console.print()
                display_user_profile(user)
                continue
            elif user_input.lower() == "/profile":
                await edit_profile_flow(db, user)
                # Refresh user profile references in session
                from app.services.user_service import UserService
                user = await UserService.get_by_id(db, user.id)
                continue
            elif user_input.lower() == "/help":
                console.print("[cyan]Available Commands:[/] /profile, /clear, /exit, /quit")
                continue
                
            # AI Inference & retrieval phase
            console.print()
            with Status("[bold magenta]Consulting medical knowledge base & routing query...", console=console):
                try:
                    from app.services.chat_service import ChatService
                    # Execute backend Chat Logic (RAG + Prompt Assembly + LLM generation)
                    _, assistant_msg, sources = await ChatService._execute_chat_logic(
                        db=db,
                        user_id=user.id,
                        conversation=conversation,
                        content=user_input,
                        language=user.preferred_lang
                    )
                    success = True
                except Exception as run_err:
                    success = False
                    error_msg = str(run_err)
            
            if success:
                # Render AI Response Panel
                md = Markdown(assistant_msg.content)
                console.print(Panel(md, title="[bold cyan]MedAssist AI Response[/bold cyan]", border_style="magenta", box=ROUNDED, expand=True))
                
                # Render sources
                if sources:
                    source_names = [s.title for s in sources]
                    console.print(f"[dim info]Sources cited: {', '.join(source_names)}[/]")
                console.print()
            else:
                console.print(Panel(f"[bold red]Diagnostic pipeline exception:[/] {error_msg}", border_style="red", title="Pipeline Error"))
                console.print()
                
    finally:
        await db.close()

if __name__ == "__main__":
    try:
        asyncio.run(chat_loop())
    except KeyboardInterrupt:
        console.print("\n[info]Session terminated. Stay healthy![/]")
