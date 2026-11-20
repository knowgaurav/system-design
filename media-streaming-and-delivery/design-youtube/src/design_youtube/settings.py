from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    service: str = "client"
    instance_id: str = "1"
    redis_port: int = 6390
    origin_delay: float = 0.08
    encoding_delay: float = 0.02
    index_delay: float = 0.5


settings = Settings()
GATEWAY = "http://127.0.0.1:8000"
UPLOAD = "http://127.0.0.1:8100"
METADATA = "http://127.0.0.1:8200"
STORAGE = "http://127.0.0.1:8300"
SEARCH = "http://127.0.0.1:8600"
