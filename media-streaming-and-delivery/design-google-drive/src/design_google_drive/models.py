"""Typed payloads crossing upload, block-storage, and publication boundaries."""

from uuid import UUID

from pydantic import BaseModel


class HealthStatus(BaseModel):
    status: str = "ok"


class UploadRequest(BaseModel):
    user_id: UUID
    file_name: str
    file_size: int
    checksum: str
    parent_folder_id: UUID | None = None
    file_id: UUID | None = None
    base_version: int = 0


class UploadInstructions(BaseModel):
    upload_id: UUID
    upload_url: str
    chunk_size: int
    total_chunks: int


class UploadSession(UploadInstructions):
    file: UploadRequest


class UploadChunk(BaseModel):
    block_hash: str
    content_base64: str


class BlockReference(BaseModel):
    block_order: int
    block_hash: str
    size: int


class UploadStatus(BaseModel):
    received_chunks: list[int]
    missing_chunks: list[int]
    total_chunks: int


class CompleteUpload(BaseModel):
    file: UploadRequest
    blocks: list[BlockReference]


class CommitResult(BaseModel):
    file_id: UUID
    version_id: UUID
    version_number: int = 1
    cursor: str


class FileVersion(BaseModel):
    file_id: UUID
    version_id: UUID
    version_number: int
    file_name: str
    file_size: int
    checksum: str


class BlockDownload(BlockReference):
    download_url: str


class DownloadManifest(FileVersion):
    blocks: list[BlockDownload]


class RestoreRequest(BaseModel):
    user_id: UUID
    version_number: int
    base_version: int
