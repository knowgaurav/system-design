"""Environment settings shared by the local process topology."""

from pathlib import Path

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(extra="ignore")

    instance_id: str = "1"
    region: str = "us"
    redis_url: str = "redis://127.0.0.1:6379"
    comment_api_url: str = "http://127.0.0.1:8000"
    database: Path = Path("prototype.db")
    batch_window_ms: int = Field(default=100, ge=0, le=1000)
    batch_size: int = Field(default=20, ge=1, le=100)
    viewer_queue_size: int = Field(default=256, ge=1)
    broadcast_topics: bool = False
    relay_delay_ms: int = Field(default=0, ge=0)


INGEST_STREAM = "comments:ingest"
