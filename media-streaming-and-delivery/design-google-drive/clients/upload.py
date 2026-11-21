"""Client-side chapter steps: split, hash, send, and complete an upload."""

import base64
import hashlib

import httpx

from design_google_drive.models import (
    BlockReference,
    CommitResult,
    UploadChunk,
    UploadInstructions,
    UploadRequest,
)
from design_google_drive.tracing import TraceContext, traced_request

API_URL = "http://127.0.0.1:8000"


def split_and_hash_file(content: bytes, chunk_size: int) -> list[UploadChunk]:
    chunks: list[UploadChunk] = []
    for position in range(0, len(content), chunk_size):
        chunk = content[position : position + chunk_size]
        chunks.append(
            UploadChunk(
                block_hash=hashlib.sha256(chunk).hexdigest(),
                content_base64=base64.b64encode(chunk).decode(),
            )
        )
    return chunks


async def start_upload(
    http_client: httpx.AsyncClient, file: UploadRequest, trace: TraceContext
) -> UploadInstructions:
    response = await traced_request(
        http_client,
        "POST",
        f"{API_URL}/files/upload",
        trace,
        json=file.model_dump(mode="json"),
    )
    response.raise_for_status()
    return UploadInstructions.model_validate(response.json())


async def send_file_chunk(
    http_client: httpx.AsyncClient,
    instructions: UploadInstructions,
    chunk_number: int,
    chunk: UploadChunk,
    trace: TraceContext,
) -> BlockReference:
    response = await traced_request(
        http_client,
        "PUT",
        f"{instructions.upload_url}/chunk/{chunk_number}",
        trace,
        json=chunk.model_dump(),
    )
    response.raise_for_status()
    return BlockReference.model_validate(response.json())


async def finish_upload(
    http_client: httpx.AsyncClient,
    instructions: UploadInstructions,
    trace: TraceContext,
) -> CommitResult:
    response = await traced_request(
        http_client,
        "POST",
        f"{API_URL}/files/upload/{instructions.upload_id}/complete",
        trace,
    )
    response.raise_for_status()
    return CommitResult.model_validate(response.json())
