from pydantic_settings import BaseSettings

GATEWAY_URL = "http://127.0.0.1:8000"
UPLOAD_URL = "http://127.0.0.1:8100"
CATALOG_URL = "http://127.0.0.1:8300"
RECOMMENDATION_URL = "http://127.0.0.1:8400"
PLAYBACK_URL = "http://127.0.0.1:8500"
ORIGIN_URL = "http://127.0.0.1:8700"
CDN_EDGE_URLS = ("http://127.0.0.1:8600", "http://127.0.0.1:8601")


class Settings(BaseSettings):
    service: str = "design_netflix"
    instance_id: str = "1"
    redis_port: int = 6391
    edge_region: str = "us-east"
    edge_isp: str = "comcast"
    edge_latency_ms: int = 5
    origin_latency_ms: int = 80
    encode_delay_ms: int = 40
    session_ttl_seconds: int = 300


settings = Settings()
