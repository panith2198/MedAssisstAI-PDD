import logging
import sys
import structlog
from app.config import settings

def setup_logging():
    """
    Configures standard library logging and structlog to unify log formatting.
    Supports pretty-printed color logs in development and JSON logs in production.
    """
    # Standard processors for formatting log payload
    shared_processors = [
        structlog.contextvars.merge_contextvars,
        structlog.processors.add_log_level,
        structlog.processors.TimeStamper(fmt="iso"),
        structlog.processors.StackInfoRenderer(),
        structlog.processors.format_exc_info,
        structlog.processors.UnicodeDecoder(),
    ]

    # Dev environment defaults to colored console renderer, production to JSON
    is_development = getattr(settings, "ENVIRONMENT", "development").lower() == "development"
    
    if is_development:
        renderer = structlog.dev.ConsoleRenderer(colors=True)
    else:
        renderer = structlog.processors.JSONRenderer()

    # Configure structlog
    structlog.configure(
        processors=shared_processors + [renderer],
        context_class=dict,
        logger_factory=structlog.stdlib.LoggerFactory(),
        wrapper_class=structlog.stdlib.BoundLogger,
        cache_logger_on_first_use=True,
    )

    # Bridge standard logging to structlog
    logging.basicConfig(
        format="%(message)s",
        stream=sys.stdout,
        level=logging.INFO if not is_development else logging.DEBUG,
    )
    
    # Silence verbose library loggers in production
    if not is_development:
        for logger_name in ["uvicorn", "uvicorn.access", "sqlalchemy.engine", "aiomysql"]:
            logging.getLogger(logger_name).setLevel(logging.WARNING)

# Initialize logging configuration
setup_logging()
logger = structlog.get_logger()
