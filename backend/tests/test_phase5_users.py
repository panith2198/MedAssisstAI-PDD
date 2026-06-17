import asyncio
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text

async def clear_db():
    print("--- Cleaning Database for User Profile Tests ---")
    async with engine.begin() as conn:
        await conn.execute(text("DELETE FROM user_health_profiles"))
        await conn.execute(text("DELETE FROM user_refresh_tokens"))
        await conn.execute(text("DELETE FROM users"))
    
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

async def run_user_tests():
    await clear_db()

    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
        
        print("\n--- 1. Registering new test user ---")
        reg_payload = {
            "email": "test_user_dev@example.com",
            "password": "SecureP@ss1",
            "full_name": "Initial Name",
            "phone": "+915555555555",
            "preferred_lang": "en",
            "date_of_birth": "1990-05-15"
        }
        res = await ac.post("/api/v1/auth/register", json=reg_payload)
        assert res.status_code == 200, res.text
        reg_data = res.json()
        
        # Verify email using Redis-captured OTP
        redis_client = cache.redis_client
        keys = await redis_client.keys("verify_email:*")
        assert len(keys) == 1, "OTP key not found in Redis"
        otp_code = keys[0].split(":")[-1]
        verify_res = await ac.post("/api/v1/auth/verify-email", json={ "token": otp_code })
        assert verify_res.status_code == 200, verify_res.text
        
        # Login to get access token
        login_res = await ac.post("/api/v1/auth/login", json={
            "email": "test_user_dev@example.com",
            "password": "SecureP@ss1"
        })
        assert login_res.status_code == 200, login_res.text
        access_token = login_res.json()["access_token"]
        headers = { "Authorization": f"Bearer {access_token}" }

        print("\n--- 2. Querying Initial GET /api/v1/users/me ---")
        res = await ac.get("/api/v1/users/me", headers=headers)
        print(f"GET status: {res.status_code}")
        assert res.status_code == 200, res.text
        user_data = res.json()
        print("Initial User Profile:", user_data)
        assert user_data["full_name"] == "Initial Name"
        assert user_data["preferred_lang"] == "en"
        assert user_data["health_profile"] is not None
        assert user_data["health_profile"]["blood_group"] is None

        print("\n--- 3. Testing PUT /api/v1/users/me ---")
        update_payload = {
            "full_name": "Updated Name",
            "preferred_lang": "hi",
            "phone": "+918888888888"
        }
        res = await ac.put("/api/v1/users/me", json=update_payload, headers=headers)
        print(f"PUT user status: {res.status_code}")
        assert res.status_code == 200, res.text
        update_data = res.json()
        print("PUT user response:", update_data)
        assert "uuid" in update_data
        assert "updated_at" in update_data

        print("\n--- 4. Testing PUT /api/v1/users/me/health-profile ---")
        health_payload = {
            "height_cm": 175.5,
            "weight_kg": 70.0,
            "blood_group": "O+",
            "allergies": ["Penicillin"],
            "chronic_conditions": ["Type 2 Diabetes"],
            "current_medications": ["Metformin 500mg"],
            "family_history": {"father": "hypertension"}
        }
        res = await ac.put("/api/v1/users/me/health-profile", json=health_payload, headers=headers)
        print(f"PUT health status: {res.status_code}")
        assert res.status_code == 200, res.text
        health_res = res.json()
        print("PUT health response:", health_res)
        assert health_res["message"] == "Health profile updated"

        print("\n--- 5. Querying final GET /api/v1/users/me ---")
        res = await ac.get("/api/v1/users/me", headers=headers)
        print(f"GET status: {res.status_code}")
        assert res.status_code == 200, res.text
        final_data = res.json()
        print("Final User Profile:", final_data)
        assert final_data["full_name"] == "Updated Name"
        assert final_data["preferred_lang"] == "hi"
        assert final_data["phone"] == "+918888888888"
        
        hp = final_data["health_profile"]
        assert hp["height_cm"] == 175.5
        assert hp["weight_kg"] == 70.0
        assert hp["blood_group"] == "O+"
        assert hp["allergies"] == ["Penicillin"]
        assert hp["chronic_conditions"] == ["Type 2 Diabetes"]
        assert hp["current_medications"] == ["Metformin 500mg"]
        assert hp["family_history"] == {"father": "hypertension"}

    print("\nALL USER & PROFILE TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_user_tests())
