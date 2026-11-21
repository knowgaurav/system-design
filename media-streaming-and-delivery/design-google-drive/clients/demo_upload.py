"""Run the chapter's upload path, then inspect its committed content and metadata."""

import asyncio
import hashlib
import random
from uuid import UUID, uuid4

import httpx
from upload import finish_upload, send_file_chunk, split_and_hash_file, start_upload
from verify_upload import verify_committed_upload, verify_unpublished

from design_google_drive.models import CommitResult, UploadRequest, UploadStatus
from design_google_drive.tracing import (
    TraceContext,
    TraceEvent,
    configure_tracing,
    new_trace,
    print_trace,
    trace_event,
    traced_request,
)


def create_demo_file() -> bytes:
    random_bytes = random.Random(42).randbytes(3 * 65536)
    return random_bytes + random_bytes[:65536]


async def drive_upload(
    http_client: httpx.AsyncClient,
    file: UploadRequest,
    content: bytes,
    trace: TraceContext,
) -> CommitResult:
    instructions = await start_upload(http_client, file, trace)
    await verify_unpublished(file.file_name, trace)
    chunks = split_and_hash_file(content, instructions.chunk_size)
    trace_event(
        TraceEvent.STATE,
        trace,
        f"split file chunks={len(chunks)}; send in reverse order",
    )
    for chunk_number in reversed(range(len(chunks))):
        await send_file_chunk(
            http_client, instructions, chunk_number, chunks[chunk_number], trace
        )
        await verify_unpublished(file.file_name, trace)
    await send_file_chunk(http_client, instructions, 1, chunks[1], trace)
    response = await traced_request(
        http_client,
        "GET",
        f"http://127.0.0.1:8000/files/upload/{instructions.upload_id}/status",
        trace,
    )
    response.raise_for_status()
    status = UploadStatus.model_validate(response.json())
    assert status.received_chunks == list(range(len(chunks)))
    assert status.missing_chunks == []
    return await finish_upload(http_client, instructions, trace)


async def run_demo() -> None:
    configure_tracing("client", "upload")
    trace = new_trace(sampled=True)
    content = create_demo_file()
    file = UploadRequest(
        user_id=UUID(int=1),
        file_name=f"report-{uuid4()}.bin",
        file_size=len(content),
        checksum=hashlib.sha256(content).hexdigest(),
    )
    async with httpx.AsyncClient() as http_client:
        result = await drive_upload(http_client, file, content, trace)
    await verify_committed_upload(result, content, trace)
    print(
        f"file_id={result.file_id} version={result.version_number} trace={trace.trace_id}"
    )
    print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(run_demo())
