from enum import StrEnum

from pydantic import BaseModel, Field


class VideoStatus(StrEnum):
    PROCESSING = "processing"
    LIVE = "live"


class UploadRequest(BaseModel):
    channel_id: int = 1
    title: str
    description: str = ""
    tags: list[str] = Field(default_factory=list)


class VideoMetadata(UploadRequest):
    video_id: int
    status: VideoStatus = VideoStatus.PROCESSING
    raw_file_url: str
    manifest_url: str = ""
    thumbnail_url: str = ""
    resolution_urls: dict[str, str] = Field(default_factory=dict)
    trace_id: str = ""
    view_count: int = 0


class UploadStarted(BaseModel):
    video_id: int
    upload_url: str
    status: VideoStatus = VideoStatus.PROCESSING


class ContentObject(BaseModel):
    content: str


class TranscodingJob(BaseModel):
    video_id: int
    raw_file_url: str
    target_resolutions: list[str] = ["240p", "480p", "720p", "1080p"]
    target_formats: list[str] = ["demo"]


class Rendition(BaseModel):
    resolution: str
    bitrate: int
    segment_urls: list[str]


class StreamingManifest(BaseModel):
    segment_seconds: float = 2
    renditions: list[Rendition]
