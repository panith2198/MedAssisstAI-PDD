import time
import json
import uuid
import os
from fastapi import FastAPI, Request, Response
from fastapi.middleware.cors import CORSMiddleware
from slowapi import _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from app.core.limiter import limiter
from app.config import settings
from app.api.v1.router import api_router
from app.utils.logger import logger

def create_app() -> FastAPI:
    """FastAPI Application Factory."""
    app = FastAPI(
        title="MedAssistAi API",
        description="Comprehensive Medical Assistant AI Backend (Symptom check, lab report analysis, RAG chat)",
        version="1.0.0",
    )

    # SlowAPI Rate Limiting Setup
    app.state.limiter = limiter
    app.add_exception_handler(RateLimitExceeded, _rate_limit_exceeded_handler)

    # CORS Middleware
    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.CORS_ORIGINS,
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    # Request ID, Timing, and Response Enveloping Middleware
    @app.middleware("http")
    async def log_and_envelope_requests(request: Request, call_next):
        start_time = time.time()
        
        # Extract or generate X-Request-ID
        request_id = request.headers.get("X-Request-ID", str(uuid.uuid4()))
        
        path = request.url.path
        
        # Exclude documentation, health check endpoints, and when testing is active
        if os.getenv("TESTING") == "1" or path.startswith(("/docs", "/redoc", "/openapi.json", "/health")):
            response = await call_next(request)
            duration = time.time() - start_time
            logger.info(
                "Request processed",
                method=request.method,
                path=request.url.path,
                status_code=response.status_code,
                duration=f"{duration:.4f}s"
            )
            return response
            
        try:
            response = await call_next(request)
        except Exception as e:
            logger.exception("Unhandled exception during request processing")
            raise e
            
        duration = time.time() - start_time
        
        # We only want to wrap JSON responses
        content_type = response.headers.get("content-type", "")
        if "application/json" not in content_type:
            logger.info(
                "Request processed (non-JSON)",
                method=request.method,
                path=request.url.path,
                status_code=response.status_code,
                duration=f"{duration:.4f}s"
            )
            return response
            
        # Read the original response body
        body = b""
        async for chunk in response.body_iterator:
            body += chunk
            
        # Parse JSON
        try:
            original_data = json.loads(body.decode("utf-8"))
        except Exception:
            # If it's not valid JSON, return original response
            logger.info(
                "Request processed (non-JSON parseable)",
                method=request.method,
                path=request.url.path,
                status_code=response.status_code,
                duration=f"{duration:.4f}s"
            )
            return Response(
                content=body,
                status_code=response.status_code,
                headers=dict(response.headers),
                media_type=response.media_type
            )
            
        # If it's already wrapped in ApiResponseDto shape, don't wrap it again
        if isinstance(original_data, dict) and all(k in original_data for k in ["success", "data", "message", "requestId", "timestamp"]):
            logger.info(
                "Request processed (already enveloped)",
                method=request.method,
                path=request.url.path,
                status_code=response.status_code,
                duration=f"{duration:.4f}s"
            )
            return Response(
                content=body,
                status_code=response.status_code,
                headers=dict(response.headers),
                media_type=response.media_type
            )
            
        # Envelope the response
        timestamp_ms = str(int(time.time() * 1000))
        if 200 <= response.status_code < 300:
            success = True
            data = original_data
            message = "Success"
        else:
            success = False
            data = None
            # Extract error message
            if isinstance(original_data, dict):
                detail = original_data.get("detail", original_data.get("message", original_data.get("error", "An error occurred")))
                if isinstance(detail, list):
                    try:
                        detail_msgs = []
                        for err in detail:
                            loc = " -> ".join(str(loc_item) for loc_item in err.get("loc", []))
                            msg = err.get("msg", "")
                            detail_msgs.append(f"{loc}: {msg}" if loc else msg)
                        message = "; ".join(detail_msgs)
                    except Exception:
                        message = str(detail)
                else:
                    message = str(detail)
            else:
                message = str(original_data)
                
        wrapped_response = {
            "success": success,
            "data": data,
            "message": message,
            "requestId": request_id,
            "timestamp": timestamp_ms
        }
        
        wrapped_content = json.dumps(wrapped_response).encode("utf-8")
        
        headers = dict(response.headers)
        headers["content-length"] = str(len(wrapped_content))
        headers["X-Request-ID"] = request_id
        
        logger.info(
            "Request processed (enveloped)",
            method=request.method,
            path=request.url.path,
            status_code=response.status_code,
            duration=f"{duration:.4f}s"
        )
        
        return Response(
            content=wrapped_content,
            status_code=response.status_code,
            headers=headers,
            media_type="application/json"
        )

    # Health Check
    @app.get("/health", tags=["Health"])
    async def health_check():
        return {"status": "healthy", "timestamp": time.time()}

    # Router Mounts
    app.include_router(api_router, prefix="/api/v1")

    return app

app = create_app()
