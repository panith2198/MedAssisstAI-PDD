import os
import sys
import subprocess
import time

TEST_DIR = os.path.dirname(os.path.abspath(__file__))
BACKEND_DIR = os.path.dirname(TEST_DIR)

TESTS = [
    ("test_phase5_auth.py", "Authentication Endpoints"),
    ("test_phase5_users.py", "User Profiles & Health Records"),
    ("test_phase5_symptoms.py", "Symptom Checker & RAG Routing"),
    ("test_phase5_labs.py", "Lab Report Upload & Analysis"),
    ("test_phase5_chat.py", "Conversational AI & SSE Streaming"),
    ("test_phase5_knowledge.py", "Knowledge Ingest & Semantic Search"),
    ("test_phase5_admin.py", "Admin Analytics & Health Check"),
]

def run_test(filename: str):
    filepath = os.path.join(TEST_DIR, filename)
    env = os.environ.copy()
    env["PYTHONPATH"] = BACKEND_DIR
    env["TESTING"] = "1"
    
    start_time = time.time()
    # Execute python process in backend dir context
    process = subprocess.Popen(
        [sys.executable, filepath],
        cwd=BACKEND_DIR,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        env=env,
        text=True
    )
    stdout, stderr = process.communicate()
    elapsed = time.time() - start_time
    
    return process.returncode == 0, elapsed, stdout, stderr

def main():
    print("=" * 80)
    print("                 MEDASSIST AI - INITIATING API ENDPOINT TESTS")
    print("=" * 80)
    print("Starting execution of all integration suites...")
    print()
    
    results = []
    overall_success = True
    
    for filename, description in TESTS:
        print(f"Running {filename:32} ({description})...", end="", flush=True)
        success, elapsed, stdout, stderr = run_test(filename)
        status = "PASS" if success else "FAIL"
        print(f" [{status}] in {elapsed:.2f}s")
        results.append((filename, description, status, elapsed, stdout, stderr))
        if not success:
            overall_success = False

    print()
    print("=" * 80)
    print("                      MEDASSIST AI API TESTING REPORT")
    print("=" * 80)
    print(f"{'Test Module':32} | {'Description':32} | {'Status':6} | {'Time':7}")
    print("-" * 80)
    for filename, description, status, elapsed, _, _ in results:
        print(f"{filename:32} | {description:32} | {status:6} | {elapsed:5.2f}s")
    print("-" * 80)
    
    passed_count = sum(1 for r in results if r[2] == "PASS")
    total_count = len(results)
    
    if overall_success:
        print(f"OVERALL STATUS: SUCCESS ({passed_count}/{total_count} test suites passed)")
    else:
        print(f"OVERALL STATUS: FAILED ({passed_count}/{total_count} test suites passed)")
        print("=" * 80)
        print("FAILURES DETAILS:")
        print()
        for filename, description, status, elapsed, stdout, stderr in results:
            if status == "FAIL":
                print(f"--- FAILURE IN: {filename} ({description}) ---")
                print("STDOUT:")
                print(stdout[-1000:]) # Last 1000 chars of stdout
                if stderr:
                    print("STDERR:")
                    print(stderr[-1000:])
                print("-" * 80)
                
    print("=" * 80)
    
    sys.exit(0 if overall_success else 1)

if __name__ == "__main__":
    main()
