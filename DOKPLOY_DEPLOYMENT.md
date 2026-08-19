# Dokploy Deployment Guide

This guide deploys the MedAssist AI backend stack on Dokploy:

- FastAPI backend API
- Celery worker
- MySQL 8.0
- Redis 7
- Persistent upload and vector index storage

Public API domain:

```text
https://medassisstai-api.welcos.in
```

## 1. DNS

Create an `A` record in your DNS provider:

```text
medassisstai-api.welcos.in -> <your Dokploy server public IPv4>
```

If your server also uses IPv6, optionally create an `AAAA` record pointing to the server IPv6.

Wait until DNS resolves before enabling HTTPS in Dokploy.

## 2. Dokploy Project

In Dokploy:

1. Create or open the project for MedAssist AI.
2. Create a new `Compose` service.
3. Use the GitHub repository:

```text
https://github.com/panith2198/MedAssisstAI-PDD.git
```

4. Branch:

```text
main
```

5. Compose path:

```text
./docker-compose.dokploy.yml
```

## 3. Environment Variables

Add the variables from `.env.dokploy.example` in Dokploy's Environment tab.

Required production values:

```text
MYSQL_DATABASE=medassist_db
MYSQL_ROOT_PASSWORD=<strong password>
SECRET_KEY=<long random secret>
FILE_ENCRYPTION_KEY=<valid Fernet key>
MISTRAL_API_KEY=<your Mistral key>
MISTRAL_MODEL=mistral-small-latest
USE_LOCAL_MODEL=false
LOCAL_MODEL_PATH=
MAX_FILE_SIZE_BYTES=10485760
CHROMA_PERSIST_DIRECTORY=/app/chroma_db
UPLOAD_DIR=/app/uploads
CORS_ORIGINS=["https://medassisstai-api.welcos.in"]
```

Optional SMTP values can be left empty unless password reset or email verification should send real email.

## 4. Domain

Use the Dokploy `Domains` tab for the Compose service.

Add this domain mapping:

```text
Domain: medassisstai-api.welcos.in
Service: api
Internal Port: 8000
Certificate Provider: Let's Encrypt
HTTPS: enabled
```

The `api` service exposes port `8000` internally. MySQL and Redis are kept private on the internal Docker network.

## 5. Deploy

Deploy the Compose service from Dokploy.

After deployment, check logs for:

- `api`
- `worker`
- `db`
- `redis`

Expected public health endpoint:

```text
https://medassisstai-api.welcos.in/health
```

Expected API documentation:

```text
https://medassisstai-api.welcos.in/docs
```

## 6. Frontend / Android API URLs

For the web app, set:

```text
VITE_API_URL=https://medassisstai-api.welcos.in/api/v1
```

For Android release builds, the current value already points to:

```text
https://api.medassist.ai/
```

Update `frontend/app/build.gradle.kts` if the Android app should use the Dokploy domain:

```text
https://medassisstai-api.welcos.in/
```

## 7. Production Notes

- Do not publish MySQL or Redis ports publicly.
- Keep the Dokploy volumes. They store MySQL data, Redis data, uploaded files, and vector indexes.
- Rotate any API keys or secrets that were previously committed or shared.
- Use Dokploy database/volume backup features for MySQL and uploaded files.
