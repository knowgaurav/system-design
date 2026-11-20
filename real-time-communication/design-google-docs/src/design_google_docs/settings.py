"""Environment configuration shared by all services."""

from pathlib import Path

from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    instance_id: str = "1"
    shard: int = 0
    redis_url: str = "redis://127.0.0.1:6381/0"
    database_path: Path = Path("prototype.db")
    document_service_url: str = "http://127.0.0.1:8000"
    snapshot_every_operations: int = 5
    session_ttl_seconds: int = 15
