"""Local service addresses and the chapter's scaled-down chunk size."""

from pathlib import Path

from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    instance_id: str = "1"
    database_url: str = "postgresql://drive:drive@127.0.0.1:5434/drive"
    block_server_url: str = "http://127.0.0.1:8100"
    cloud_storage_url: str = "http://127.0.0.1:8200"
    sync_service_url: str = "http://127.0.0.1:8300"
    object_database: Path = Path("objects.db")
    chunk_size: int = 65536


settings = Settings()
