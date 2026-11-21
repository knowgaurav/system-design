"""Block Server: verified content-addressed upload (chapter 4.1 and 6.1).

A3 upload_file_chunk orchestrates verification, storage, and acknowledgment.
A3a verify_chunk_checksum checks SHA-256 against the received bytes.
A4 store_content_addressed_block skips already stored hashes.
A5 record_received_chunk acknowledges storage by numbered upload position.
"""

import base64
import hashlib
from uuid import UUID

from fastapi import HTTPException

from design_google_drive import upload_store
from design_google_drive.models import BlockReference, UploadChunk
from design_google_drive.settings import settings
from design_google_drive.tracing import TraceEvent, trace_event, traced_request
from design_google_drive.wiring import (
    DatabaseDependency,
    HttpClientDependency,
    TraceDependency,
    create_app,
)

app = create_app("block_server")


def verify_chunk_checksum(chunk: UploadChunk, trace: TraceDependency) -> bytes:
    """Upload A3a: verify the SHA-256 content identity before accepting the chunk."""
    content = base64.b64decode(chunk.content_base64)
    if hashlib.sha256(content).hexdigest() != chunk.block_hash:
        trace_event(TraceEvent.REJECT, trace, "chunk SHA-256 mismatch")
        raise HTTPException(status_code=422, detail="Chunk checksum mismatch")
    trace_event(TraceEvent.STATE, trace, f"checksum verified {chunk.block_hash[:12]}")
    return content


async def store_content_addressed_block(
    chunk: UploadChunk, http_client: HttpClientDependency, trace: TraceDependency
) -> None:
    """Upload A4: store an absent hash, reusing an existing object's bytes."""
    storage_url = f"{settings.cloud_storage_url}/blocks/{chunk.block_hash}"
    presence = await traced_request(http_client, "HEAD", storage_url, trace)
    if presence.status_code == 404:
        response = await traced_request(
            http_client, "PUT", storage_url, trace, json=chunk.model_dump()
        )
        response.raise_for_status()
    else:
        presence.raise_for_status()
        trace_event(TraceEvent.STATE, trace, f"reuse block {chunk.block_hash[:12]}")


async def record_received_chunk(
    upload_id: UUID,
    block: BlockReference,
    database: DatabaseDependency,
    trace: TraceDependency,
) -> BlockReference:
    """Upload A5: acknowledge this chunk position only after its object is stored."""
    await upload_store.upsert_received_chunk(database, upload_id, block)
    trace_event(TraceEvent.WRITE, trace, f"received chunk={block.block_order}")
    return block


@app.put("/files/upload/{upload_id}/chunk/{chunk_number}")
async def upload_file_chunk(
    upload_id: UUID,
    chunk_number: int,
    chunk: UploadChunk,
    database: DatabaseDependency,
    http_client: HttpClientDependency,
    trace: TraceDependency,
) -> BlockReference:
    """Upload A3: verify a chunk, store by hash, then acknowledge its position."""
    content = verify_chunk_checksum(chunk, trace)
    await store_content_addressed_block(chunk, http_client, trace)
    block = BlockReference(
        block_order=chunk_number, block_hash=chunk.block_hash, size=len(content)
    )
    return await record_received_chunk(upload_id, block, database, trace)
