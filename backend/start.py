import subprocess
import sys
import os
import time

def main():
    try:
        if hasattr(sys.stdout, 'reconfigure'):
            sys.stdout.reconfigure(encoding='utf-8')
        if hasattr(sys.stderr, 'reconfigure'):
            sys.stderr.reconfigure(encoding='utf-8')
    except Exception:
        pass
        
    print("🚀 Starting MedAssist AI Services (Uvicorn + Celery)...")
    
    # Define commands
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
    
    processes = []
    
    try:
        # Start Celery
        print("Starting Celery Worker...")
        celery_proc = subprocess.Popen(celery_cmd, stdout=sys.stdout, stderr=sys.stderr)
        processes.append(celery_proc)
        
        # Give Celery a brief moment to start
        time.sleep(1)
        
        # Start Uvicorn
        print("Starting FastAPI Uvicorn Server...")
        uvicorn_proc = subprocess.Popen(uvicorn_cmd, stdout=sys.stdout, stderr=sys.stderr)
        processes.append(uvicorn_proc)
        
        print("\n✨ Both services are running. Press Ctrl+C to stop both.\n")
        
        # Wait for both processes
        while True:
            # Check if any process has exited
            for proc in processes:
                if proc.poll() is not None:
                    # One of the processes exited, terminate the other
                    print(f"⚠️ Process {proc.args} exited with code {proc.returncode}. Stopping other services...")
                    raise KeyboardInterrupt
            time.sleep(1)
            
    except KeyboardInterrupt:
        print("\n🛑 Stopping all services...")
        for proc in processes:
            if proc.poll() is None:
                print(f"Terminating process: {proc.args}")
                proc.terminate()
        
        # Wait for processes to exit
        for proc in processes:
            try:
                proc.wait(timeout=5)
            except subprocess.TimeoutExpired:
                proc.kill()
                
        print("✅ All services stopped successfully.")

if __name__ == "__main__":
    main()