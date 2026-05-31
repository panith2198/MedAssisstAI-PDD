from sqlalchemy import Column, DateTime, func
from sqlalchemy.dialects.mysql import DATETIME
from sqlalchemy.orm import declarative_base, declared_attr

class CustomBase:
    @declared_attr
    def __tablename__(cls) -> str:
        # Convert CamelCase class name to snake_case table name by default if not overridden
        import re
        name = cls.__name__
        # Insert underscore before capital letters, except the first one
        snake = re.sub(r'(?<!^)(?=[A-Z])', '_', name).lower()
        return snake

# Define TimestampMixin to automatically add created_at and updated_at columns
class TimestampMixin:
    created_at = Column(
        DateTime().with_variant(DATETIME(fsp=6), "mysql"),
        nullable=False,
        server_default=func.now(6)
    )
    updated_at = Column(
        DateTime().with_variant(DATETIME(fsp=6), "mysql"),
        nullable=False,
        server_default=func.now(6),
        onupdate=func.now(6)
    )

Base = declarative_base(cls=CustomBase)
