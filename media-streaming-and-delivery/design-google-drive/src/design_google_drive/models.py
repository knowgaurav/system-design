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
    session: UploadSession
    blocks: list[BlockReference]


class CommitResult(BaseModel):
    file_id: UUID
    version_id: UUID
    version_number: int = 1
    cursor: str
