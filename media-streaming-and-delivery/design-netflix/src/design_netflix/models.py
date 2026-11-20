from enum import StrEnum

from pydantic import BaseModel


class ContentStatus(StrEnum):
    PROCESSING = "processing"
    READY = "ready"


class SubscriptionTier(StrEnum):
    BASIC = "Basic"
    STANDARD = "Standard"
    PREMIUM = "Premium"


class UploadRequest(BaseModel):
    content_id: str
    title: str
    genre: str
    maturity_rating: str = "PG-13"
    available_regions: list[str] = ["us-east", "us-west"]
    raw_payload: str
    proactive_push: bool = True
    popularity: int = 100


class ContentMetadata(BaseModel):
    content_id: str
    title: str
    genre: str
    duration_seconds: int = 0
    maturity_rating: str = "PG-13"
    available_regions: list[str] = ["us-east", "us-west"]
    status: ContentStatus = ContentStatus.PROCESSING
    manifest_url: str = ""
    popularity: int = 100


class TranscodingJob(BaseModel):
    content_id: str
    raw_key: str
    proactive_push: bool


class QualityVariant(BaseModel):
    resolution: str
    bitrate_kbps: int
    codec: str
    segment_paths: list[str]


class StreamingManifest(BaseModel):
    content_id: str
    segment_duration_seconds: int
    segment_count: int
    vmaf_score: float
    variants: list[QualityVariant]


class StorageObject(BaseModel):
    object_key: str
    payload: str


class ObjectBatch(BaseModel):
    content_id: str
    objects: list[StorageObject]


class EdgeStatus(BaseModel):
    instance_id: str
    region: str
    isp: str
    active_load: int
    cached_content_ids: list[str]
