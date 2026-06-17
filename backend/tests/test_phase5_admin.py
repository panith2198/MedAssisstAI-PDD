import asyncio
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text

async def clear_db():
    print("--- Cleaning Database for Admin Tests ---")
    async with engine.begin() as conn:
        await conn.execute(text("DELETE FROM users WHERE email IN ('test_admin_user@example.com', 'test_admin_admin@example.com')"))
    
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

async def set_user_admin(email: str):
    print(f"Setting {email} as admin in DB...")
    async with engine.begin() as conn:
        await conn.execute(text(f"UPDATE users SET role = 'admin' WHERE email = :email"), {"email": email})
    print("Done.")

async def run_admin_tests():
    await clear_db()

    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
        
        # --- 1. Register, Verify, and Login Regular User ---
        print("\n--- 1. Registering Regular User ---")
        reg_res = await ac.post("/api/v1/auth/register", json={
            "email": "test_admin_user@example.com",
            "password": "SecureP@ss1",
            "full_name": "Regular User",
            "phone": "+918888888801",
            "preferred_lang": "en",
            "date_of_birth": "1990-01-01"
        })
        assert reg_res.status_code == 200, reg_res.text
        
        redis_client = cache.redis_client
        keys = await redis_client.keys("verify_email:*")
        otp_code = keys[0].split(":")[-1]
        verify_res = await ac.post("/api/v1/auth/verify-email", json={ "token": otp_code })
        assert verify_res.status_code == 200, verify_res.text
        
        login_res = await ac.post("/api/v1/auth/login", json={
            "email": "test_admin_user@example.com",
            "password": "SecureP@ss1"
        })
        assert login_res.status_code == 200
        user_token = login_res.json()["access_token"]
        user_headers = { "Authorization": f"Bearer {user_token}" }

        # --- 2. Test Admin Stats Endpoint as Regular User ---
        print("\n--- 2. Testing /admin/stats as Regular User (RBAC Block) ---")
        stats_res = await ac.get("/api/v1/admin/stats", headers=user_headers)
        assert stats_res.status_code == 200
        assert stats_res.json() == {"error": "Unauthorized"}

        # --- 3. Register, Verify, and Login Admin User ---
        print("\n--- 3. Registering Admin User ---")
        await redis_client.flushall()
        
        reg_admin_res = await ac.post("/api/v1/auth/register", json={
            "email": "test_admin_admin@example.com",
            "password": "SecureP@ss1",
            "full_name": "Admin User",
            "phone": "+918888888802",
            "preferred_lang": "en",
            "date_of_birth": "1980-01-01"
        })
        assert reg_admin_res.status_code == 200, reg_admin_res.text
        
        admin_keys = await redis_client.keys("verify_email:*")
        admin_otp_code = admin_keys[0].split(":")[-1]
        verify_admin_res = await ac.post("/api/v1/auth/verify-email", json={ "token": admin_otp_code })
        assert verify_admin_res.status_code == 200, verify_admin_res.text
        
        await set_user_admin("test_admin_admin@example.com")
        
        admin_login = await ac.post("/api/v1/auth/login", json={
            "email": "test_admin_admin@example.com",
            "password": "SecureP@ss1"
        })
        assert admin_login.status_code == 200
        admin_token = admin_login.json()["access_token"]
        admin_headers = { "Authorization": f"Bearer {admin_token}" }

        # --- 4. Test Admin Stats Endpoint as Admin ---
        print("\n--- 4. Testing /admin/stats as Admin ---")
        stats_admin_res = await ac.get("/api/v1/admin/stats", headers=admin_headers)
        assert stats_admin_res.status_code == 200
        data = stats_admin_res.json()
        print("Admin Stats Response:", data)
        assert "users_count" in data
        assert "active_sessions" in data

        # --- 5. Test root /health endpoint ---
        print("\n--- 5. Testing root /health endpoint ---")
        health_res = await ac.get("/health")
        assert health_res.status_code == 200
        health_data = health_res.json()
        print("Health check response:", health_data)
        assert health_data["status"] == "healthy"
        assert "timestamp" in health_data

    print("\nALL ADMIN ENDPOINT TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_admin_tests())
