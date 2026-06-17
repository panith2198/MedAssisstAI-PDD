import asyncio
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text
from unittest.mock import patch

async def clear_db():
    print("--- Cleaning Database for Symptom Analyzer Tests ---")
    async with engine.begin() as conn:
        await conn.execute(text("DELETE FROM users WHERE email = 'test_symptom_dev@example.com'"))
    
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

async def run_symptom_tests():
    await clear_db()

    mock_ai_response = (
        "{\n"
        '  "urgency": "medium",\n'
        '  "urgency_reason": "Fever 3+ days warrants evaluation",\n'
        '  "symptoms_identified": [{"name": "Headache", "icd10": "R51"}, {"name": "Fever", "icd10": "R50.9"}],\n'
        '  "differential_diagnoses": [\n'
        '    {"condition": "Viral Fever", "probability": "high", "icd10": "B34.9"},\n'
        '    {"condition": "Dengue Fever", "probability": "moderate", "icd10": "A97.9"}\n'
        '  ],\n'
        '  "advice": "Rest and hydration advised. Consult doctor if fever exceeds 103°F.",\n'
        '  "when_to_seek_care": "Immediately if seizures, stiff neck, or rash develop.",\n'
        '  "disclaimer": "This is not a medical diagnosis. Consult a qualified physician."\n'
        "}"
    )

    with patch("app.services.symptom_service.ai_engine.generate_chat", return_value=(mock_ai_response, "mock-model")):
        async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
            
            print("\n--- 1. Registering new test user ---")
            reg_payload = {
                "email": "test_symptom_dev@example.com",
                "password": "SecureP@ss1",
                "full_name": "Symptom Patient",
                "phone": "+914444444444",
                "preferred_lang": "hi",
                "date_of_birth": "1992-08-20"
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
                "email": "test_symptom_dev@example.com",
                "password": "SecureP@ss1"
            })
            assert login_res.status_code == 200, login_res.text
            access_token = login_res.json()["access_token"]
            headers = { "Authorization": f"Bearer {access_token}" }

            print("\n--- 2. Testing POST /api/v1/symptoms/analyze (Hindi) ---")
            payload = {
                "text": "Mujhe sar dard aur bukhar hai teen din se",
                "language": "hi",
                "include_history": True,
                "urgency_check": True
            }
            res = await ac.post("/api/v1/symptoms/analyze", json=payload, headers=headers)
            print(f"Analyze status: {res.status_code}")
            assert res.status_code == 200, res.text
            data = res.json()
            print("Symptom Analysis Response:")
            for k, v in data.items():
                safe_v = str(v).encode("ascii", "replace").decode("ascii")
                print(f"  {k}: {safe_v}")
                
            check_id = data["check_id"]
            assert "check_id" in data
            assert data["urgency"] in ["low", "medium", "high", "emergency"]
            assert "urgency_reason" in data
            assert isinstance(data["symptoms_identified"], list)
            assert isinstance(data["differential_diagnoses"], list)
            assert "advice" in data
            assert "when_to_seek_care" in data
            assert "disclaimer" in data
            assert data["response_language"] == "hi"

            print("\n--- 3. Testing POST /api/v1/symptoms/analyze with History Enabled ---")
            second_payload = {
                "text": "My head still hurts and fever is not going away.",
                "language": "en",
                "include_history": True,
                "urgency_check": True
            }
            res = await ac.post("/api/v1/symptoms/analyze", json=second_payload, headers=headers)
            print(f"Second Analyze status: {res.status_code}")
            assert res.status_code == 200, res.text
            second_data = res.json()
            assert second_data["response_language"] == "en"

            print("\n--- 4. Testing GET /api/v1/symptoms/history ---")
            res = await ac.get("/api/v1/symptoms/history?page=1&page_size=10", headers=headers)
            print(f"History status: {res.status_code}")
            assert res.status_code == 200, res.text
            history_data = res.json()
            print(f"Total history checks: {history_data['total']}")
            assert history_data["total"] >= 2
            assert len(history_data["items"]) >= 2
            assert history_data["page"] == 1
            assert history_data["page_size"] == 10
            assert history_data["items"][0]["check_id"] is not None

            print("\n--- 5. Testing GET /api/v1/symptoms/{check_id} ---")
            res = await ac.get(f"/api/v1/symptoms/{check_id}", headers=headers)
            print(f"Retrieval status: {res.status_code}")
            assert res.status_code == 200, res.text
            get_data = res.json()
            assert get_data["check_id"] == check_id
            assert get_data["response_language"] == "hi"

    print("\nALL SYMPTOM CHECKER ENDPOINT TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_symptom_tests())
