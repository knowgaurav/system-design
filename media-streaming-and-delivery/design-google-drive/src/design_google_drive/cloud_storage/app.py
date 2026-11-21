"""Cloud Storage: substitute object storage (chapter 4.1 and 6.4).

A4a check_storage_block checks content identity without downloading bytes.
A4b put_storage_block inserts an immutable hash-keyed object.
B3a get_storage_block returns a block directly to the downloading device.
"""

import base64

from fastapi import HTTPException, Response

from design_google_drive import object_store
from design_google_drive.models import HealthStatus, UploadChunk
from design_google_drive.tracing import TraceEvent, trace_event
from design_google_drive.wiring import (
    ObjectStoreDependency,
    TraceDependency,
    create_app,
)

app = create_app("cloud_storage")


@app.head("/blocks/{block_hash}")
async def check_storage_block(
    block_hash: str, database: ObjectStoreDependency, trace: TraceDependency
) -> Response:
    """Upload A4a: check whether the content-addressed object already exists."""
    present = await object_store.contains_block(database, block_hash)
    trace_event(TraceEvent.READ, trace, f"object {block_hash[:12]} present={present}")
    if present:
        return Response(status_code=200)
    return Response(status_code=404)


@app.put("/blocks/{block_hash}")
async def put_storage_block(
    block_hash: str,
    chunk: UploadChunk,
    database: ObjectStoreDependency,
    trace: TraceDependency,
) -> HealthStatus:
    """Upload A4b: insert immutable bytes using their verified content hash."""
    await object_store.insert_block(
        database, block_hash, base64.b64decode(chunk.content_base64)
    )
    trace_event(TraceEvent.WRITE, trace, f"object {block_hash[:12]}")
    return HealthStatus()


@app.get("/blocks/{block_hash}")
async def get_storage_block(
    block_hash: str, database: ObjectStoreDependency, trace: TraceDependency
) -> UploadChunk:
    """Download B3a: serve immutable content directly from the block store."""
    content = await object_store.read_block(database, block_hash)
    trace_event(TraceEvent.READ, trace, f"download object {block_hash[:12]}")
    if content is None:
        raise HTTPException(status_code=404, detail="Block not found")
    return UploadChunk(
        block_hash=block_hash, content_base64=base64.b64encode(content).decode()
    )
