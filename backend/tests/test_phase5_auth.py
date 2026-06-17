import os
os.environ["TESTING"] = "1"
import asyncio
from httpx import AsyncClient, ASGITransport
from app.main import app
from app.db.session import engine
from app.utils.cache import cache
from sqlalchemy import text

async def clear_db():
    print("--- Cleaning Database for Auth Tests ---")
    async with engine.begin() as conn:
        # Cascade delete is handled by database FKs
        await conn.execute(text("DELETE FROM users WHERE email = 'test_auth_dev@example.com'"))
    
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

async def run_auth_tests():
    await clear_db()
    
    # We will use httpx's AsyncClient with ASGITransport to route requests directly to the FastAPI app.
    async with AsyncClient(transport=ASGITransport(app=app), base_url="http://test") as ac:
        
        print("\n--- 1. Testing POST /api/v1/auth/register ---")
        reg_payload = {
            "email": "test_auth_dev@example.com",
            "password": "SecureP@ss1",
            "full_name": "Ravi Kumar",
            "phone": "+919876543210",
            "preferred_lang": "te",
            "date_of_birth": "1990-05-15"
        }
        res = await ac.post("/api/v1/auth/register", json=reg_payload)
        print(f"Register status: {res.status_code}")
        assert res.status_code == 200, res.text
        data = res.json()
        print("Register Response Data:", data)
        assert "user" in data
        assert data["user"]["email"] == "test_auth_dev@example.com"
        assert "uuid" in data["user"]
        assert "access_token" in data
        assert "refresh_token" in data
        
        print("\n--- 2. Extracting Verification OTP from Redis ---")
        redis_client = cache.redis_client
        all_keys = await redis_client.keys("*")
        print("ALL REDIS KEYS:", all_keys)
        keys = await redis_client.keys("verify_email:*")
        assert len(keys) == 1, f"No OTP found in Redis. Keys: {keys}"
        otp_key = keys[0]
        otp_code = otp_key.split(":")[-1]
        print(f"Discovered OTP: {otp_code}")

        print("\n--- 3. Testing POST /api/v1/auth/verify-email ---")
        verify_payload = { "token": otp_code }
        res = await ac.post("/api/v1/auth/verify-email", json=verify_payload)
        print(f"Verify Email status: {res.status_code}")
        assert res.status_code == 200, res.text
        assert res.json()["message"] == "Email verified"
        
        # Test verify-email with invalid token raises 400
        res = await ac.post("/api/v1/auth/verify-email", json={ "token": "invalid" })
        print(f"Verify Email with invalid token status: {res.status_code}")
        assert res.status_code == 400

        print("\n--- 4. Testing POST /api/v1/auth/login ---")
        login_payload = {
            "email": "test_auth_dev@example.com",
            "password": "SecureP@ss1"
        }
        res = await ac.post("/api/v1/auth/login", json=login_payload)
        print(f"Login status: {res.status_code}")
        assert res.status_code == 200, res.text
        login_data = res.json()
        print("Login Response Data:", login_data)
        assert "access_token" in login_data
        assert "refresh_token" in login_data
        assert login_data["token_type"] == "Bearer"
        assert login_data["expires_in"] == 3600
        
        access_token = login_data["access_token"]
        refresh_token = login_data["refresh_token"]

        print("\n--- 5. Testing GET /api/v1/users/me (Authenticated) ---")
        headers = { "Authorization": f"Bearer {access_token}" }
        res = await ac.get("/api/v1/users/me", headers=headers)
        print(f"Get User Me status: {res.status_code}")
        assert res.status_code == 200, res.text
        me_data = res.json()
        print("User Me Data:", me_data)
        assert me_data["email"] == "test_auth_dev@example.com"
        assert me_data["is_verified"] is True

        print("\n--- 6. Testing POST /api/v1/auth/refresh ---")
        # Test Refresh via Body
        refresh_payload = { "refresh_token": refresh_token }
        res = await ac.post("/api/v1/auth/refresh", json=refresh_payload)
        print(f"Refresh via Body status: {res.status_code}")
        assert res.status_code == 200, res.text
        refresh_data = res.json()
        print("Refresh via Body Response:", refresh_data)
        assert "access_token" in refresh_data
        assert refresh_data["expires_in"] == 3600

        # Extract the rotated refresh token from cookies
        rotated_refresh_token = res.cookies.get("refresh_token")
        assert rotated_refresh_token is not None, "Rotated refresh token cookie is missing"
        assert rotated_refresh_token != refresh_token, "Refresh token was not rotated on use"

        # Test Refresh via Header using the new rotated refresh token
        res = await ac.post("/api/v1/auth/refresh", headers={"Authorization": f"Bearer {rotated_refresh_token}"})
        print(f"Refresh via Header status: {res.status_code}")
        assert res.status_code == 200, res.text
        refresh_data_hdr = res.json()
        print("Refresh via Header Response:", refresh_data_hdr)
        assert "access_token" in refresh_data_hdr

        # Test that using the old refresh token raises 401 (Replay prevention)
        res = await ac.post("/api/v1/auth/refresh", json={ "refresh_token": refresh_token })
        print(f"Refresh with old token raises status: {res.status_code}")
        assert res.status_code == 401

        # Test Refresh with invalid token raises 401
        res = await ac.post("/api/v1/auth/refresh", json={ "refresh_token": "invalid_refresh" })
        print(f"Refresh with invalid token status: {res.status_code}")
        assert res.status_code == 401

        print("\n--- 7. Testing POST /api/v1/auth/forgot-password ---")
        forgot_payload = { "email": "test_auth_dev@example.com" }
        res = await ac.post("/api/v1/auth/forgot-password", json=forgot_payload)
        print(f"Forgot password status: {res.status_code}")
        assert res.status_code == 200, res.text
        assert res.json()["message"] == "Reset code sent if email exists"
        
        # Double check Redis for reset password key
        reset_keys = await redis_client.keys("reset_password:*")
        assert len(reset_keys) == 1
        
        reset_otp = await redis_client.get(reset_keys[0])
        if isinstance(reset_otp, bytes):
            reset_otp = reset_otp.decode("utf-8")
        print(f"Discovered Reset password OTP: {reset_otp}")

        print("\n--- 7.5 Testing POST /api/v1/auth/reset-password ---")
        # Test reset password with invalid OTP
        invalid_reset_payload = {
            "email": "test_auth_dev@example.com",
            "otp": "000000",
            "new_password": "NewSecureP@ss1"
        }
        res = await ac.post("/api/v1/auth/reset-password", json=invalid_reset_payload)
        print(f"Reset password with invalid OTP status: {res.status_code}")
        assert res.status_code == 400

        # Test reset password with valid OTP
        valid_reset_payload = {
            "email": "test_auth_dev@example.com",
            "otp": reset_otp,
            "new_password": "NewSecureP@ss1"
        }
        res = await ac.post("/api/v1/auth/reset-password", json=valid_reset_payload)
        print(f"Reset password with valid OTP status: {res.status_code}")
        assert res.status_code == 200, res.text
        assert res.json()["message"] == "Password reset successfully"

        # Verify key deleted from Redis
        reset_keys_after = await redis_client.keys("reset_password:*")
        assert len(reset_keys_after) == 0

        # Test logging in with new password
        login_payload_new = {
            "email": "test_auth_dev@example.com",
            "password": "NewSecureP@ss1"
        }
        res = await ac.post("/api/v1/auth/login", json=login_payload_new)
        print(f"Login with new password status: {res.status_code}")
        assert res.status_code == 200, res.text
        assert "access_token" in res.json()


        print("\n--- 8. Testing POST /api/v1/auth/logout ---")
        # Log out using the access token
        res = await ac.post("/api/v1/auth/logout", headers=headers)
        print(f"Logout status: {res.status_code}")
        assert res.status_code == 200, res.text
        assert res.json()["message"] == "Logged out successfully"
        
        # Try requesting a protected endpoint to ensure the token is blacklisted.
        res = await ac.get("/api/v1/users/me", headers=headers)
        print(f"Get User Me with blacklisted token status: {res.status_code}")
        assert res.status_code == 401

    print("\nALL AUTH TESTS PASSED SUCCESSFULLY!")

if __name__ == "__main__":
    asyncio.run(run_auth_tests())
