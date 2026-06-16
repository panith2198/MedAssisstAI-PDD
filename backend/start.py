import subprocess
import sys
import os
import time
import threading
from collections import deque
import asyncio

# Ensure backend root is in sys.path
sys.path.append(os.path.dirname(os.path.abspath(__file__)))

try:
    from rich.console import Console
    from rich.panel import Panel
    from rich.text import Text
    from rich.live import Live
    from rich.table import Table
    from rich.layout import Layout
    from rich.align import Align
    from rich.status import Status
    from rich.box import ROUNDED, DOUBLE
    from rich.ansi import AnsiDecoder
    HAS_RICH = True
except ImportError:
    HAS_RICH = False

# Fallback imports if rich isn't installed (though it should be)
try:
    from app.config import settings
    from app.db.session import engine
    from sqlalchemy import text
    import redis
    HAS_DEPS = True
except ImportError:
    HAS_DEPS = False

console = Console() if HAS_RICH else None
ansi_decoder = AnsiDecoder() if HAS_RICH else None

# Deques to hold process log lines
UVICORN_LOGS = deque(maxlen=15)
CELERY_LOGS = deque(maxlen=15)

def read_stream(stream, log_deque):
    """Reads lines from a subprocess stream and appends them to a log deque."""
    try:
        for line in iter(stream.readline, b''):
            decoded_line = line.decode('utf-8', errors='replace').rstrip()
            if decoded_line:
                log_deque.append(decoded_line)
    except Exception:
        pass
    finally:
        try:
            stream.close()
        except Exception:
            pass

def check_database():
    """Validates DB connectivity."""
    if not HAS_DEPS:
        return "Unknown (Missing deps)", False
    try:
        # Quick synchronous execution wrapper for testing DB connection
        from sqlalchemy import create_engine
        sync_url = settings.DATABASE_URL.replace("mysql+aiomysql://", "mysql+pymysql://")
        sync_engine = create_engine(sync_url, connect_args={"connect_timeout": 3})
        with sync_engine.connect() as conn:
            conn.execute(text("SELECT 1"))
        return "Connected [green]●[/]", True
    except Exception as e:
        return f"Error: {str(e)[:30]} [red]●[/]", False

def check_redis():
    """Validates Redis connectivity."""
    if not HAS_DEPS:
        return "Unknown (Missing deps)", False
    try:
        r = redis.from_url(settings.REDIS_URL, socket_timeout=3)
        r.ping()
        return "Connected [green]●[/]", True
    except Exception as e:
        return f"Error: {str(e)[:30]} [red]●[/]", False

def get_header_panel():
    """Generates the ASCII and text banner for the dashboard."""
    banner_text = (
        "[bold cyan]"
        " __  __          _    _                _     _            ___  \n"
        "|  \\/  |  ___ __| |  / \\   ___ ___ (_) __| |_  __ _  |_ _| \n"
        "| |\\/| | / _ \\ _` | / _ \\ / __/ __|| |/ __| __|/ _` |  | |  \n"
        "| |  | ||  __/ (_| |/ ___ \\\\__ \\__ \\| |\\__ \\ |_| (_| |  | |  \n"
        "|_|  |_| \\___|\\__,_/_/   \\_\\___/___/|_||___/\\__|\\__,_| |___|\n"
        "[/bold cyan]\n"
        "[bold magenta]FastAPI Asynchronous Engine & Celery Worker Launcher[/bold magenta]\n"
        "[dim]Press [bold yellow]Ctrl+C[/bold yellow] at any time to gracefully terminate both services[/dim]"
    )
    return Panel(Align.center(banner_text), border_style="cyan", box=DOUBLE)

def make_status_table(db_status, redis_status, celery_proc, uvicorn_proc):
    """Generates a table showing the status of databases and running processes."""
    table = Table(title="System & Process Status", border_style="magenta", box=ROUNDED, expand=True)
    table.add_column("Component", style="cyan")
    table.add_column("Status", style="yellow")
    table.add_column("Details", style="green")

    table.add_row("Database (MySQL)", db_status[0], "medassist_db via SQLAlchemy")
    table.add_row("Redis Cache & Broker", redis_status[0], settings.REDIS_URL if HAS_DEPS else "Unknown")
    
    celery_status = "[green]Running[/]" if celery_proc.poll() is None else f"[red]Exited ({celery_proc.poll()})[/]"
    table.add_row("Celery Worker", celery_status, f"PID: {celery_proc.pid} | -P solo" if celery_proc.poll() is None else "N/A")
    
    uvicorn_status = "[green]Running[/]" if uvicorn_proc.poll() is None else f"[red]Exited ({uvicorn_proc.poll()})[/]"
    table.add_row("FastAPI Uvicorn", uvicorn_status, f"PID: {uvicorn_proc.pid} | http://localhost:8000" if uvicorn_proc.poll() is None else "N/A")
    
    return table

def render_logs(log_deque, title, border_color):
    """Converts ANSI logs to rich text for terminal rendering inside a panel."""
    log_text = Text()
    for line in list(log_deque):
        try:
            # Safely parse and convert ANSI escape sequences to Rich formatting
            parsed_line = Text.from_ansi(line)
            log_text.append(parsed_line)
            log_text.append("\n")
        except Exception:
            log_text.append(line + "\n")
    return Panel(log_text, title=title, border_style=border_color, box=ROUNDED)

def main():
    if not HAS_RICH:
        # Fallback if rich is not installed
        print("🚀 Starting MedAssist AI Services (Uvicorn + Celery)...")
        uvicorn_cmd = [sys.executable, "-m", "uvicorn", "app.main:app", "--reload", "--host", "0.0.0.0", "--port", "8000"]
        celery_cmd = [sys.executable, "-m", "celery", "-A", "app.core.celery_app", "worker", "--loglevel=info", "-P", "solo"]
        processes = []
        try:
            print("Starting Celery Worker...")
            celery_proc = subprocess.Popen(celery_cmd, stdout=sys.stdout, stderr=sys.stderr)
            processes.append(celery_proc)
            time.sleep(1)
            print("Starting FastAPI Uvicorn Server...")
            uvicorn_proc = subprocess.Popen(uvicorn_cmd, stdout=sys.stdout, stderr=sys.stderr)
            processes.append(uvicorn_proc)
            print("\n✨ Both services are running. Press Ctrl+C to stop both.\n")
            while True:
                for proc in processes:
                    if proc.poll() is not None:
                        print(f"⚠️ Process {proc.args} exited. Stopping other services...")
                        raise KeyboardInterrupt
                time.sleep(1)
        except KeyboardInterrupt:
            print("\n🛑 Stopping all services...")
            for proc in processes:
                if proc.poll() is None:
                    proc.terminate()
            for proc in processes:
                try:
                    proc.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    proc.kill()
            print("✅ All services stopped successfully.")
            return

    # Clear screen for full dashboard experience
    os.system('cls' if os.name == 'nt' else 'clear')
    console.print(get_header_panel())
    console.print()

    # Pre-flight checks with spinners
    db_status = ("Checking...", False)
    redis_status = ("Checking...", False)

    with Status("[bold yellow]Running pre-flight system diagnostics...", console=console) as status:
        status.update("[bold yellow]Verifying MySQL database connection...")
        db_status = check_database()
        time.sleep(0.5)
        
        status.update("[bold yellow]Verifying Redis broker connection...")
        redis_status = check_redis()
        time.sleep(0.5)
        
        status.update("[bold green]Diagnostics complete! Booting subprocesses...")
        time.sleep(0.5)

    # Booting commands
    uvicorn_cmd = [
        sys.executable, "-m", "uvicorn", 
        "app.main:app", 
        "--reload", 
        "--host", "0.0.0.0", 
        "--port", "8000"
    ]
    
    celery_cmd = [
        sys.executable, "-m", "celery", 
        "-A", "app.core.celery_app", 
        "worker", 
        "--loglevel=info", 
        "-P", "solo"
    ]

    # Spawn processes with pipes
    try:
        celery_proc = subprocess.Popen(celery_cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        time.sleep(0.5)
        uvicorn_proc = subprocess.Popen(uvicorn_cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    except Exception as e:
        console.print(Panel(f"[bold red]Failed to spawn subprocesses:[/] {str(e)}", border_style="red"))
        return

    # Start thread readers
    celery_thread = threading.Thread(target=read_stream, args=(celery_proc.stdout, CELERY_LOGS), daemon=True)
    uvicorn_thread = threading.Thread(target=read_stream, args=(uvicorn_proc.stdout, UVICORN_LOGS), daemon=True)
    celery_thread.start()
    uvicorn_thread.start()

    # Setup Rich live console layout
    layout = Layout()
    layout.split(
        Layout(name="header", size=4),
        Layout(name="body", ratio=1)
    )
    layout["body"].split_row(
        Layout(name="left", ratio=1),
        Layout(name="right", ratio=1)
    )

    try:
        with Live(layout, screen=True, console=console, refresh_per_second=4) as live:
            while True:
                # 1. Update pre-flight statuses periodically
                # Check subprocess status
                celery_poll = celery_proc.poll()
                uvicorn_poll = uvicorn_proc.poll()
                
                if celery_poll is not None or uvicorn_poll is not None:
                    # One of the processes exited, exit layout loop
                    break

                # 2. Render components into layout
                status_table = make_status_table(db_status, redis_status, celery_proc, uvicorn_proc)
                layout["header"].update(status_table)
                
                layout["left"].update(render_logs(UVICORN_LOGS, "FastAPI Uvicorn Service Logs", "green"))
                layout["right"].update(render_logs(CELERY_LOGS, "Celery Worker Service Logs", "blue"))
                
                time.sleep(0.25)
                
    except KeyboardInterrupt:
        pass
    finally:
        # Gracefully shut down processes
        os.system('cls' if os.name == 'nt' else 'clear')
        console.print(get_header_panel())
        console.print()
        
        with Status("[bold red]Stopping all processes...", console=console) as status:
            for proc, name in [(celery_proc, "Celery"), (uvicorn_proc, "Uvicorn")]:
                if proc.poll() is None:
                    status.update(f"[bold red]Terminating {name} (PID: {proc.pid})...")
                    proc.terminate()
            
            # Wait with timeout
            for proc, name in [(celery_proc, "Celery"), (uvicorn_proc, "Uvicorn")]:
                try:
                    proc.wait(timeout=3)
                except subprocess.TimeoutExpired:
                    status.update(f"[bold red]Force-killing {name} (PID: {proc.pid})...")
                    proc.kill()
                    
        console.print("[bold green]✔ All processes stopped successfully.[/]")

if __name__ == "__main__":
    main()
