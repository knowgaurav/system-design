"""Download B1-B4: fetch a manifest, download blocks concurrently, verify the file."""

import asyncio
import base64
import hashlib
from uuid import UUID

import httpx

from design_google_drive.models import BlockDownload, DownloadManifest, UploadChunk
from design_google_drive.tracing import (
    TraceContext,
    TraceEvent,
    trace_event,
    traced_request,
)


async def fetch_file_manifest(
    http_client: httpx.AsyncClient,
    file_id: UUID,
    version_number: int | None,
    trace: TraceContext,
) -> DownloadManifest:
    parameters: dict[str, int] = {}
    if version_number is not None:
        parameters["version"] = version_number
    response = await traced_request(
        http_client,
        "GET",
        f"http://127.0.0.1:8000/files/{file_id}/download",
        trace,
        params=parameters,
    )
    response.raise_for_status()
    return DownloadManifest.model_validate(response.json())


async def download_one_block(
    http_client: httpx.AsyncClient,
    block: BlockDownload,
    concurrency: asyncio.Semaphore,
    trace: TraceContext,
) -> UploadChunk:
    async with concurrency:
        response = await traced_request(http_client, "GET", block.download_url, trace)
        response.raise_for_status()
        return UploadChunk.model_validate(response.json())


async def download_file_blocks(
    http_client: httpx.AsyncClient, manifest: DownloadManifest, trace: TraceContext
) -> list[UploadChunk]:
    concurrency = asyncio.Semaphore(3)
    downloads: list[asyncio.Task[UploadChunk]] = []
    async with asyncio.TaskGroup() as tasks:
        for block in manifest.blocks:
            downloads.append(
                tasks.create_task(
                    download_one_block(http_client, block, concurrency, trace)
                )
            )
    return [download.result() for download in downloads]


def reassemble_and_verify_file(
    manifest: DownloadManifest, chunks: list[UploadChunk], trace: TraceContext
) -> bytes:
    content = bytearray()
    positions = [block.block_order for block in manifest.blocks]
    assert positions == list(range(len(manifest.blocks)))
    for block, chunk in zip(manifest.blocks, chunks, strict=True):
        decoded = base64.b64decode(chunk.content_base64)
        assert chunk.block_hash == block.block_hash
        assert hashlib.sha256(decoded).hexdigest() == block.block_hash
        assert len(decoded) == block.size
        content.extend(decoded)
    assert len(content) == manifest.file_size
    assert hashlib.sha256(content).hexdigest() == manifest.checksum
    trace_event(
        TraceEvent.STATE,
        trace,
        f"verified v{manifest.version_number} bytes={len(content)} checksum={manifest.checksum[:12]}",
    )
    return bytes(content)
