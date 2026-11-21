"""Cloud Storage: substitute object storage (chapter 4.1 and 6.4).

A4a check_storage_block checks content identity without downloading bytes.
A4b put_storage_block inserts an immutable hash-keyed object.
"""

import base64

from fastapi import Response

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
