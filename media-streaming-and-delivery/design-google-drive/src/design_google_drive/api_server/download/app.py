"""API Server: downloads and revision restoration (chapter 3.2, 4.1, and 5.2).

B1 read_file_version reads immutable metadata for the requested version.
B2 generate_block_download_urls points the device directly at Cloud Storage.
B5 prepare_restored_version reuses historical references without receiving bytes.
B5 restore_file_version publishes those references as a new current version.
"""

from uuid import UUID

from fastapi import APIRouter, HTTPException

from design_google_drive import metadata_store
from design_google_drive.api_server.publication.app import commit_uploaded_file
from design_google_drive.models import (
    BlockDownload,
    CommitResult,
    CompleteUpload,
    DownloadManifest,
    FileVersion,
    RestoreRequest,
    UploadRequest,
)
from design_google_drive.settings import settings
from design_google_drive.tracing import TraceEvent, trace_event
from design_google_drive.wiring import (
    DatabaseDependency,
    HttpClientDependency,
    TraceDependency,
)

router = APIRouter()


async def read_file_version(
    file_id: UUID,
    version_number: int | None,
    database: DatabaseDependency,
    trace: TraceDependency,
) -> FileVersion:
    """Download B1: read the latest or an explicitly requested immutable version."""
    version = await metadata_store.fetch_file_version(database, file_id, version_number)
    trace_event(TraceEvent.READ, trace, f"file version requested={version_number}")
    if version is None:
        raise HTTPException(status_code=404, detail="File version not found")
    return version


async def generate_block_download_urls(
    version: FileVersion,
    database: DatabaseDependency,
    trace: TraceDependency,
) -> DownloadManifest:
    """Download B2: return ordered block references and direct local storage URLs."""
    blocks = await metadata_store.fetch_version_blocks(database, version.version_id)
    downloads: list[BlockDownload] = []
    for block in blocks:
        downloads.append(
            BlockDownload(
                **block.model_dump(),
                download_url=f"{settings.cloud_storage_url}/blocks/{block.block_hash}",
            )
        )
    trace_event(
        TraceEvent.READ,
        trace,
        f"download manifest v{version.version_number} blocks={len(blocks)}",
    )
    return DownloadManifest(**version.model_dump(), blocks=downloads)


@router.get("/files/{file_id}/download")
async def download_file(
    file_id: UUID,
    database: DatabaseDependency,
    trace: TraceDependency,
    version: int | None = None,
) -> DownloadManifest:
    """Download B1-B2: select a version and return its direct-download manifest."""
    file_version = await read_file_version(file_id, version, database, trace)
    return await generate_block_download_urls(file_version, database, trace)


async def prepare_restored_version(
    version: FileVersion,
    restore: RestoreRequest,
    database: DatabaseDependency,
    trace: TraceDependency,
) -> CompleteUpload:
    """Restore B5a: reuse the historical size, checksum, and ordered block list."""
    blocks = await metadata_store.fetch_version_blocks(database, version.version_id)
    file = UploadRequest(
        user_id=restore.user_id,
        file_id=version.file_id,
        file_name=version.file_name,
        file_size=version.file_size,
        checksum=version.checksum,
        base_version=restore.base_version,
    )
    trace_event(
        TraceEvent.READ,
        trace,
        f"restore v{version.version_number} reuses {len(blocks)} references",
    )
    return CompleteUpload(file=file, blocks=blocks)


@router.post("/files/{file_id}/restore")
async def restore_file_version(
    file_id: UUID,
    restore: RestoreRequest,
    database: DatabaseDependency,
    http_client: HttpClientDependency,
    trace: TraceDependency,
) -> CommitResult:
    """Restore B5: publish a historical manifest as the next current version."""
    version = await read_file_version(file_id, restore.version_number, database, trace)
    upload = await prepare_restored_version(version, restore, database, trace)
    return await commit_uploaded_file(upload, http_client, trace)
