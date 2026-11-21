"""Drive actual version creation, explicit-version reads, and metadata-only restore."""

import hashlib
from uuid import UUID

import httpx
from download import (
    download_file_blocks,
    fetch_file_manifest,
    reassemble_and_verify_file,
)
from upload import finish_upload, send_file_chunk, split_and_hash_file, start_upload

from design_google_drive.models import (
    CommitResult,
    DownloadManifest,
    RestoreRequest,
    UploadRequest,
)
from design_google_drive.tracing import TraceContext, traced_request


async def upload_revision(
    http_client: httpx.AsyncClient,
    content: bytes,
    trace: TraceContext,
    file_id: UUID | None = None,
    base_version: int = 0,
) -> CommitResult:
    file = UploadRequest(
        user_id=UUID(int=1),
        file_name="revision-demo.bin",
        file_size=len(content),
        checksum=hashlib.sha256(content).hexdigest(),
        file_id=file_id,
        base_version=base_version,
    )
    instructions = await start_upload(http_client, file, trace)
    chunks = split_and_hash_file(content, instructions.chunk_size)
    for chunk_number, chunk in enumerate(chunks):
        await send_file_chunk(http_client, instructions, chunk_number, chunk, trace)
    return await finish_upload(http_client, instructions, trace)


async def download_expected_version(
    http_client: httpx.AsyncClient,
    file_id: UUID,
    version_number: int | None,
    expected_content: bytes,
    trace: TraceContext,
) -> DownloadManifest:
    manifest = await fetch_file_manifest(http_client, file_id, version_number, trace)
    chunks = await download_file_blocks(http_client, manifest, trace)
    content = reassemble_and_verify_file(manifest, chunks, trace)
    assert content == expected_content, "Historical file bytes changed"
    return manifest


async def restore_file_version(
    http_client: httpx.AsyncClient,
    file_id: UUID,
    historical_version: int,
    base_version: int,
    trace: TraceContext,
) -> CommitResult:
    restore = RestoreRequest(
        user_id=UUID(int=1),
        version_number=historical_version,
        base_version=base_version,
    )
    response = await traced_request(
        http_client,
        "POST",
        f"http://127.0.0.1:8000/files/{file_id}/restore",
        trace,
        json=restore.model_dump(mode="json"),
    )
    response.raise_for_status()
    return CommitResult.model_validate(response.json())
