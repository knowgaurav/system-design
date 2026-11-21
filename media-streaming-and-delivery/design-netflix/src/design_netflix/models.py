from enum import StrEnum

from pydantic import BaseModel


class ContentStatus(StrEnum):
    PROCESSING = "processing"
    READY = "ready"


class SubscriptionTier(StrEnum):
    BASIC = "Basic"
    STANDARD = "Standard"
    PREMIUM = "Premium"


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


class UploadRequest(ContentMetadata):
    raw_payload: str
    proactive_push: bool = True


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


class UserAccount(BaseModel):
    user_id: str
    subscription_tier: SubscriptionTier
    region: str


class UserProfile(BaseModel):
    profile_id: str
    user_id: str
    name: str
    is_kids_profile: bool


class ViewingHistoryEntry(BaseModel):
    profile_id: str
    content_id: str
    watched_at: int
    progress_seconds: int
    completed: bool


class RecommendationRow(BaseModel):
    title: str
    row_type: str
    content_ids: list[str]
    progress_by_content: dict[str, int] = {}


class RecommendationResponse(BaseModel):
    profile_id: str
    rows: list[RecommendationRow]


class CatalogItem(BaseModel):
    content_id: str
    title: str
    genre: str
    maturity_rating: str
    duration_seconds: int
    progress_percent: int | None = None


class CatalogRow(BaseModel):
    title: str
    row_type: str
    items: list[CatalogItem]


class CatalogResponse(BaseModel):
    user_id: str
    profile_id: str
    rows: list[CatalogRow]
