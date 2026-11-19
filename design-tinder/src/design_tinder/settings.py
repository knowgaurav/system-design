"""Environment configuration shared across Design Tinder services."""

from pathlib import Path

from pydantic import AliasChoices, Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="TINDER_")

    instance_id: str = Field(default="1", validation_alias=AliasChoices("INSTANCE_ID", "TINDER_INSTANCE_ID"))
    redis_url: str = "redis://127.0.0.1:6379/0"
    db_path: Path = Path("tinder.db")
    profile_service_url: str = "http://127.0.0.1:8000"
    recommendation_service_url: str = "http://127.0.0.1:8100"
    swipe_service_url: str = "http://127.0.0.1:8200"
    messaging_service_url: str = "http://127.0.0.1:8300"
    notification_service_url: str = "http://127.0.0.1:8400"
    profile_cache_ttl_sec: int = 300
    rec_cache_ttl_sec: int = 300
    atomic_match: bool = True
