import asyncio
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text
from unittest.mock import patch, MagicMock
from app.services.lab_report_service import LabReportService

async def clear_db():
    print("--- Cleaning Database for Lab Analyzer Tests ---")
    async with engine.begin() as conn:
        await conn.execute(text("DELETE FROM users WHERE email = 'test_lab_dev@example.com'"))
    
    # Clean Redis leftover keys
    try:
        redis_client = cache.redis_client
        verify_keys = await redis_client.keys("verify_email:*")
        for k in verify_keys:
            await redis_client.delete(k)
        reset_keys = await redis_client.keys("reset_password:*")
        for k in reset_keys:
            await redis_client.delete(k)
    except Exception:
        pass
        
    print("Cleaned successfully.")

async def run_analyze_task(report_uuid, user_id):
    from app.db.session import AsyncSessionLocal
    async with AsyncSessionLocal() as db:
        await LabReportService.async_analyze_report(db, report_uuid, user_id)

def mock_delay(report_uuid, user_id):
    print(f"[Mock Celery] Queued async task for report {report_uuid}")
    asyncio.create_task(run_analyze_task(report_uuid, user_id))

async def run_lab_tests():
    await clear_db()

    mock_pdf_result = {
        "total_pages": 1,
        "ocr_applied": False,
        "pages": [{"page_number": 1, "text": "Hemoglobin 11.2 g/dL, WBC 12.0 x10^3/uL", "tables": [], "is_ocr": False}],
        "full_text": "Hemoglobin 11.2 g/dL, WBC 12.0 x10^3/uL"
    }

    mock_ai_response = (
        "{\n"
        '  "summary": "Hemoglobin is below normal range suggesting possible anemia.",\n'
        '  "key_findings": ["Hemoglobin of 11.2 g/dL is low.", "WBC of 12.0 is slightly high."],\n'
        '  "recommendations": ["Follow up with a CBC in 2 weeks.", "Consult doctor if fatigued."]\n'
        "}"
    )

    # Patch:
    # 1. process_lab_report_task.delay to run task synchronously on event loop
    # 2. PDFParser.parse_pdf to skip parsing invalid PDF binary structure
    # 3. ai_engine.generate_chat to return structured mock AI response
    with patch("app.api.v1.lab_reports.process_lab_report_task.delay", side_effect=mock_delay), \
         patch("app.services.lab_report_service.PDFParser.parse_pdf", return_value=mock_pdf_result), \
         patch("app.services.lab_report_service.ai_engine.generate_chat", return_value=(mock_ai_response, "mock-model")):
         
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
            
            print("\n--- 1. Registering new test user ---")
            reg_payload = {
                "email": "test_lab_dev@example.com",
                "password": "SecureP@ss1",
                "full_name": "Lab Patient",
                "phone": "+915555555555",
                "preferred_lang": "en",
                "date_of_birth": "1990-01-01"
            }
            res = await ac.post("/api/v1/auth/register", json=reg_payload)
            assert res.status_code == 200, res.text
            
            # Verify email using Redis-captured OTP
            redis_client = cache.redis_client
            keys = await redis_client.keys("verify_email:*")
            assert len(keys) == 1, "OTP key not found in Redis"
            otp_code = keys[0].split(":")[-1]
            verify_res = await ac.post("/api/v1/auth/verify-email", json={ "token": otp_code })
            assert verify_res.status_code == 200, verify_res.text
            
            # Login to get access token
            login_res = await ac.post("/api/v1/auth/login", json={
                "email": "test_lab_dev@example.com",
                "password": "SecureP@ss1"
            })
            assert login_res.status_code == 200, login_res.text
            access_token = login_res.json()["access_token"]
            headers = { "Authorization": f"Bearer {access_token}" }

            print("\n--- 2. Testing POST /api/v1/lab-reports/upload ---")
            files = { "file": ("test_report.pdf", b"%PDF-1.4 mock pdf structure", "application/pdf") }
            data = { "report_date": "2026-03-15", "notes": "Checking hemoglobin levels" }
            res = await ac.post("/api/v1/lab-reports/upload", files=files, data=data, headers=headers)
            print(f"Upload status: {res.status_code}")
            assert res.status_code == 200, res.text
            upload_data = res.json()
            assert "report_id" in upload_data
            assert upload_data["status"] == "processing"
            assert "poll_url" in upload_data
            report_id = upload_data["report_id"]

            print("\n--- 3. Testing GET /api/v1/lab-reports/{report_id}/status (processing state) ---")
            status_res = await ac.get(f"/api/v1/lab-reports/{report_id}/status", headers=headers)
            print(f"Status (immediate) status: {status_res.status_code}")
            assert status_res.status_code == 200, status_res.text
            status_data = status_res.json()
            assert status_data["report_id"] == report_id
            
            # Wait for background task processing to complete
            print("Waiting for mock Celery analysis to finish...")
            await asyncio.sleep(1.0)

            print("\n--- 4. Testing GET /api/v1/lab-reports/{report_id}/status (done state) ---")
            status_res = await ac.get(f"/api/v1/lab-reports/{report_id}/status", headers=headers)
            print(f"Status (delayed) status: {status_res.status_code}")
            assert status_res.status_code == 200, status_res.text
            status_data = status_res.json()
            print("Lab Report Interpretation:")
            for k, v in status_data.items():
                safe_val = str(v).encode("ascii", "replace").decode("ascii")
                print(f"  {k}: {safe_val}")

            assert status_data["status"] == "done"
            assert len(status_data["biomarkers"]) >= 2
            assert "suggesting possible anemia" in status_data["summary"]
            assert status_data["ai_analysis"]["key_findings"] is not None
            assert len(status_data["anomalies"]) > 0
            assert "Hemoglobin" in status_data["anomalies"][0]["marker"]

            print("\n--- 5. Testing GET /api/v1/lab-reports (List All) ---")
            list_res = await ac.get("/api/v1/lab-reports", headers=headers)
            print(f"List reports status: {list_res.status_code}")
            assert list_res.status_code == 200, list_res.text
            list_data = list_res.json()
            assert list_data["total"] == 1
            assert list_data["items"][0]["uuid"] == report_id

            print("\n--- 6. Testing DELETE /api/v1/lab-reports/{report_id} (Soft Delete) ---")
            delete_res = await ac.delete(f"/api/v1/lab-reports/{report_id}", headers=headers)
            print(f"Delete report status: {delete_res.status_code}")
            assert delete_res.status_code == 200, delete_res.text
            assert delete_res.json()["message"] == "Report deleted"

            print("\n--- 7. Verifying Soft Delete effect on List and Status retrieval ---")
            # List should be empty now
            list_res2 = await ac.get("/api/v1/lab-reports", headers=headers)
            assert list_res2.status_code == 200
            assert list_res2.json()["total"] == 0

            # Status retrieval should return 404
            status_res2 = await ac.get(f"/api/v1/lab-reports/{report_id}/status", headers=headers)
            assert status_res2.status_code == 404

    print("\nALL LAB REPORT ANALYZER ENDPOINT TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_lab_tests())
