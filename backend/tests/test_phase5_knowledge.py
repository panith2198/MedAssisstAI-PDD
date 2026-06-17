import asyncio
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text
from unittest.mock import patch

async def clear_db():
    print("--- Cleaning Database for Knowledge Base Tests ---")
    async with engine.begin() as conn:
        await conn.execute(text("DELETE FROM users WHERE email IN ('test_kb_user@example.com', 'test_kb_admin@example.com')"))
    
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

async def run_kb_tests():
    await clear_db()

    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
        
        # --- 1. Register and Verify Regular User ---
        print("\n--- 1. Registering Regular User ---")
        reg_res = await ac.post("/api/v1/auth/register", json={
            "email": "test_kb_user@example.com",
            "password": "SecureP@ss1",
            "full_name": "KB Patient",
            "phone": "+919999999901",
            "preferred_lang": "en",
            "date_of_birth": "1990-01-01"
        })
        assert reg_res.status_code == 200, reg_res.text
        
        # Redis OTP extraction
        redis_client = cache.redis_client
        user_otp_keys = await redis_client.keys("verify_email:*")
        # filter for test_kb_user OTP if multiple exist
        otp_code = None
        for key in user_otp_keys:
            val = await redis_client.get(key)
            # check the user email inside verification payload if cached, or just pop the matching key
            # Since we cleared DB, there should be 1 key
            otp_code = key.split(":")[-1]
            
        verify_res = await ac.post("/api/v1/auth/verify-email", json={ "token": otp_code })
        assert verify_res.status_code == 200, verify_res.text
        
        user_login = await ac.post("/api/v1/auth/login", json={
            "email": "test_kb_user@example.com",
            "password": "SecureP@ss1"
        })
        assert user_login.status_code == 200
        user_token = user_login.json()["access_token"]
        user_headers = { "Authorization": f"Bearer {user_token}" }

        # --- 2. Register and Verify Admin User ---
        print("\n--- 2. Registering Admin User ---")
        # Clear redis keys so we don't conflict OTP keys
        await redis_client.flushall()
        
        reg_admin_res = await ac.post("/api/v1/auth/register", json={
            "email": "test_kb_admin@example.com",
            "password": "SecureP@ss1",
            "full_name": "KB Admin",
            "phone": "+919999999902",
            "preferred_lang": "en",
            "date_of_birth": "1980-01-01"
        })
        assert reg_admin_res.status_code == 200, reg_admin_res.text
        
        admin_otp_keys = await redis_client.keys("verify_email:*")
        admin_otp_code = admin_otp_keys[0].split(":")[-1]
        verify_admin_res = await ac.post("/api/v1/auth/verify-email", json={ "token": admin_otp_code })
        assert verify_admin_res.status_code == 200, verify_admin_res.text
        
        # Grant admin role
        await set_user_admin("test_kb_admin@example.com")
        
        admin_login = await ac.post("/api/v1/auth/login", json={
            "email": "test_kb_admin@example.com",
            "password": "SecureP@ss1"
        })
        assert admin_login.status_code == 200
        admin_token = admin_login.json()["access_token"]
        admin_headers = { "Authorization": f"Bearer {admin_token}" }

        # --- 3. Test RBAC: Non-admin trying to ingest document ---
        print("\n--- 3. Testing RBAC Ingestion Block (Regular User) ---")
        ingest_payload = {
            "title": "WHO Iron Deficiency Guidelines 2024",
            "url": "https://example.com/who-iron-guidelines.html",
            "category": "guideline",
            "language": "en"
        }
        res_rbac = await ac.post("/api/v1/knowledge/ingest", json=ingest_payload, headers=user_headers)
        print(f"RBAC response status: {res_rbac.status_code}")
        assert res_rbac.status_code == 403, res_rbac.text
        assert "Admin credentials required" in res_rbac.json()["detail"]

        # --- 4. Test Ingestion by Admin ---
        print("\n--- 4. Testing Document Ingestion (Admin User) ---")
        res_ingest = await ac.post("/api/v1/knowledge/ingest", json=ingest_payload, headers=admin_headers)
        print(f"Ingestion response status: {res_ingest.status_code}")
        assert res_ingest.status_code == 200, res_ingest.text
        ingest_data = res_ingest.json()
        print(f"Ingested: {ingest_data}")
        assert "document_id" in ingest_data
        assert ingest_data["chunks_indexed"] > 0
        doc_id = ingest_data["document_id"]

        # Test idempotence (subsequent request with same content returns skipped or identical)
        res_ingest_dup = await ac.post("/api/v1/knowledge/ingest", json=ingest_payload, headers=admin_headers)
        assert res_ingest_dup.status_code == 200
        assert res_ingest_dup.json()["document_id"] == doc_id

        # --- 5. Test Semantic Search ---
        print("\n--- 5. Testing Semantic Search (Regular User) ---")
        search_res = await ac.get("/api/v1/knowledge/search?q=iron+deficiency&top_k=5&category=guideline", headers=user_headers)
        print(f"Search status: {search_res.status_code}")
        assert search_res.status_code == 200, search_res.text
        search_data = search_res.json()
        print("Search results count:", len(search_data["results"]))
        assert len(search_data["results"]) > 0
        first_result = search_data["results"][0]
        print("Top result fields:")
        for k, v in first_result.items():
            print(f"  {k}: {v}")
        assert "title" in first_result
        assert "content" in first_result
        assert "score" in first_result
        assert first_result["score"] >= 0.0 and first_result["score"] <= 1.0

        # Try searching a category that doesn't exist
        search_res_empty = await ac.get("/api/v1/knowledge/search?q=iron+deficiency&top_k=5&category=nonexistent", headers=user_headers)
        assert search_res_empty.status_code == 200
        assert len(search_res_empty.json()["results"]) == 0

    print("\nALL KNOWLEDGE BASE ENDPOINT TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_kb_tests())
