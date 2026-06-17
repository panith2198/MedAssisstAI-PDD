from typing import List
from pydantic_settings import BaseSettings, SettingsConfigDict
from pydantic import Field

class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=True,
        extra="ignore"
    )

    # General App Config
    ENV: str = Field("development", env="ENV")
    DEBUG: bool = Field(True, env="DEBUG")
    SECRET_KEY: str = Field("super-secret-key-change-in-production-deployments", env="SECRET_KEY")
    CORS_ORIGINS: List[str] = Field(
        [
            "http://localhost:3000",
            "http://127.0.0.1:3000",
            "http://localhost:5173",
            "http://127.0.0.1:5173",
            "http://localhost:5174",
            "http://127.0.0.1:5174",
            "http://localhost:4173",
            "http://127.0.0.1:4173",
            "http://localhost:8000",
            "http://127.0.0.1:8000"
        ],
        env="CORS_ORIGINS"
    )

    # Database (MySQL via XAMPP with async driver aiomysql)
    DATABASE_URL: str = Field("mysql+aiomysql://root@localhost/medassist_db", env="DATABASE_URL")

    # Redis Cache & Session Store
    REDIS_URL: str = Field("redis://localhost:6379/0", env="REDIS_URL")

    # Celery Background Jobs
    CELERY_BROKER_URL: str = Field("redis://localhost:6379/1", env="CELERY_BROKER_URL")
    CELERY_RESULT_BACKEND: str = Field("redis://localhost:6379/1", env="CELERY_RESULT_BACKEND")

    # Security & Auth
    JWT_ALGORITHM: str = Field("HS256", env="JWT_ALGORITHM")
    ACCESS_TOKEN_EXPIRE_MINUTES: int = Field(60, env="ACCESS_TOKEN_EXPIRE_MINUTES") # 1 hour
    REFRESH_TOKEN_EXPIRE_DAYS: int = Field(7, env="REFRESH_TOKEN_EXPIRE_DAYS") # 7 days

    # AI Config
    MISTRAL_API_KEY: str = Field("", env="MISTRAL_API_KEY")
    MISTRAL_MODEL: str = Field("mistral-small-latest", env="MISTRAL_MODEL")
    USE_LOCAL_MODEL: bool = Field(False, env="USE_LOCAL_MODEL")
    LOCAL_MODEL_PATH: str = Field("", env="LOCAL_MODEL_PATH")

    # Vector DB / Chroma
    CHROMA_PERSIST_DIRECTORY: str = Field("./chroma_db", env="CHROMA_PERSIST_DIRECTORY")

    # File Storage Settings
    UPLOAD_DIR: str = Field("uploads", env="UPLOAD_DIR")
    MAX_FILE_SIZE_BYTES: int = Field(10 * 1024 * 1024, env="MAX_FILE_SIZE_BYTES") # 10MB limit
    FILE_ENCRYPTION_KEY: str = Field("GzT5L-eJ8FpSwXk3Y9m-VqPr5D2W4N7B_K6z9a1Mh4g=", env="FILE_ENCRYPTION_KEY")

    # SMTP Configuration
    SMTP_HOST: str = Field("smtp.gmail.com", env="SMTP_HOST")
    SMTP_PORT: int = Field(587, env="SMTP_PORT")
    SMTP_USER: str = Field("", env="SMTP_USER")
    SMTP_PASSWORD: str = Field("", env="SMTP_PASSWORD")
    SMTP_FROM: str = Field("", env="SMTP_FROM")

settings = Settings()
