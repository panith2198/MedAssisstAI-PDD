import asyncio
import json
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text
from unittest.mock import patch, MagicMock

async def clear_db():
    print("--- Cleaning Database for Chat Tests ---")
    async with engine.begin() as conn:
        await conn.execute(text("DELETE FROM users WHERE email = 'test_chat_dev@example.com'"))
    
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

async def run_chat_tests():
    await clear_db()

    mock_pdf_result = {
        "total_pages": 1,
        "ocr_applied": False,
        "pages": [{"page_number": 1, "text": "Hemoglobin 11.2 g/dL, WBC 12.0 x10^3/uL", "tables": [], "is_ocr": False}],
        "full_text": "Hemoglobin 11.2 g/dL, WBC 12.0 x10^3/uL"
    }

    async def mock_generate_chat(messages, system_prompt=None, max_tokens=1024):
        if system_prompt and "clinical chatbot" in system_prompt:
            return "Low hemoglobin (11.2 g/dL) suggests your red blood cells are lower than normal.", "mock-model"
        else:
            # Lab analysis JSON
            return (
                "{\n"
                '  "summary": "Hemoglobin is below normal range suggesting possible anemia.",\n'
                '  "key_findings": ["Hemoglobin of 11.2 g/dL is low.", "WBC of 12.0 is high."],\n'
                '  "recommendations": ["Follow up with a CBC.", "Consult doctor."]\n'
                "}"
            ), "mock-model"

    # Patch:
    # 1. process_lab_report_task.delay to run synchronously
    # 2. PDFParser.parse_pdf to mock text extraction
    # 3. ai_engine.generate_chat to return mock data dynamically
    from app.services.lab_report_service import LabReportService
    async def mock_run_analyze_task(report_uuid, user_id):
        from app.db.session import AsyncSessionLocal
        async with AsyncSessionLocal() as db:
            await LabReportService.async_analyze_report(db, report_uuid, user_id)

    def mock_delay(report_uuid, user_id):
        asyncio.create_task(mock_run_analyze_task(report_uuid, user_id))

    with patch("app.api.v1.lab_reports.process_lab_report_task.delay", side_effect=mock_delay), \
         patch("app.services.lab_report_service.PDFParser.parse_pdf", return_value=mock_pdf_result), \
         patch("app.ai.engine.ai_engine.generate_chat", side_effect=mock_generate_chat):
         
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
            
            print("\n--- 1. Registering new test user ---")
            reg_payload = {
                "email": "test_chat_dev@example.com",
                "password": "SecureP@ss1",
                "full_name": "Chat Patient",
                "phone": "+915555555556",
                "preferred_lang": "en",
                "date_of_birth": "1990-01-01"
            }
            res = await ac.post("/api/v1/auth/register", json=reg_payload)
            assert res.status_code == 200, res.text
            
            # OTP verification
            redis_client = cache.redis_client
            keys = await redis_client.keys("verify_email:*")
            assert len(keys) == 1, "OTP key not found in Redis"
            otp_code = keys[0].split(":")[-1]
            verify_res = await ac.post("/api/v1/auth/verify-email", json={ "token": otp_code })
            assert verify_res.status_code == 200, verify_res.text
            
            # Login
            login_res = await ac.post("/api/v1/auth/login", json={
                "email": "test_chat_dev@example.com",
                "password": "SecureP@ss1"
            })
            assert login_res.status_code == 200, login_res.text
            access_token = login_res.json()["access_token"]
            headers = { "Authorization": f"Bearer {access_token}" }

            print("\n--- 2. Uploading a Lab Report to link with conversation ---")
            files = { "file": ("test_report.pdf", b"%PDF-1.4 mock pdf structure", "application/pdf") }
            data = { "report_date": "2026-03-15", "notes": "Initial analysis" }
            res = await ac.post("/api/v1/lab-reports/upload", files=files, data=data, headers=headers)
            assert res.status_code == 200, res.text
            report_id = res.json()["report_id"]
            
            # Wait for background task processing to complete
            await asyncio.sleep(0.5)

            print("\n--- 3. Testing POST /api/v1/chat/conversations (Link context) ---")
            create_payload = {
                "context_type": "lab",
                "reference_id": report_id,
                "title": "My CBC Results Conversation"
            }
            conv_res = await ac.post("/api/v1/chat/conversations", json=create_payload, headers=headers)
            print(f"Create conversation status: {conv_res.status_code}")
            assert conv_res.status_code == 200, conv_res.text
            conv_data = conv_res.json()
            assert "conversation_id" in conv_data
            conv_uuid = conv_data["conversation_id"]

            print("\n--- 4. Testing POST /api/v1/chat/conversations/{conv_id}/messages (JSON format) ---")
            msg_payload = {
                "content": "What does my low hemoglobin mean?",
                "language": "en"
            }
            msg_res = await ac.post(f"/api/v1/chat/conversations/{conv_uuid}/messages", json=msg_payload, headers=headers)
            print(f"Send message JSON status: {msg_res.status_code}")
            assert msg_res.status_code == 200, msg_res.text
            msg_data = msg_res.json()
            print("Response fields:")
            for k, v in msg_data.items():
                print(f"  {k}: {v}")
            assert "message_id" in msg_data
            assert msg_data["role"] == "assistant"
            assert "Low hemoglobin" in msg_data["content"]
            assert len(msg_data["sources"]) > 0

            print("\n--- 5. Testing POST /api/v1/chat/conversations/{conv_id}/messages (SSE streaming) ---")
            sse_headers = dict(headers)
            sse_headers["Accept"] = "text/event-stream"
            
            # Use ac.stream to stream the response
            async with ac.stream("POST", f"/api/v1/chat/conversations/{conv_uuid}/messages", json=msg_payload, headers=sse_headers) as response:
                print(f"Stream connection status: {response.status_code}")
                assert response.status_code == 200
                
                print("Streaming events:")
                events_received = []
                async for line in response.aiter_lines():
                    if line.startswith("data:"):
                        event_data = json.loads(line.replace("data: ", "", 1).strip())
                        print(f"  Event: {event_data}")
                        events_received.append(event_data)
                
                assert len(events_received) > 1
                # First event contains sources and message_id
                assert "sources" in events_received[0]
                assert "message_id" in events_received[0]
                # Subsequent events contain content chunks
                assert "content" in events_received[1]

            print("\n--- 6. Testing GET /api/v1/chat/conversations/{conv_id}/messages (History) ---")
            hist_res = await ac.get(f"/api/v1/chat/conversations/{conv_uuid}/messages", headers=headers)
            print(f"Get history status: {hist_res.status_code}")
            assert hist_res.status_code == 200, hist_res.text
            hist_data = hist_res.json()
            print(f"Total messages in thread: {hist_data['total']}")
            # We had:
            # 1. User message (JSON)
            # 2. Assistant reply (JSON)
            # 3. User message (SSE)
            # 4. Assistant reply (SSE)
            # Total should be 4 messages!
            assert hist_data["total"] == 4
            assert len(hist_data["messages"]) == 4
            assert hist_data["messages"][0]["role"] == "user"
            assert hist_data["messages"][1]["role"] == "assistant"
            assert hist_data["messages"][2]["role"] == "user"
            assert hist_data["messages"][3]["role"] == "assistant"

    print("\nALL CHAT AND CONVERSATIONAL AI ENDPOINT TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_chat_tests())
