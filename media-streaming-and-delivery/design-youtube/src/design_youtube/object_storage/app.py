"""Object Storage (3.2): upload, processing, and delivery flows.
B2 store_upload_part -> B2a complete_multipart_upload.
C6 write_processed_object; A7a/C1a read_storage_object.
"""

from fastapi import APIRouter

from design_youtube import store, wiring
from design_youtube.models import ContentObject
from design_youtube.tracing import trace_event

router = APIRouter()


@router.put("/uploads/{video_id}/{part_number}")
async def store_upload_part(video_id: int, part_number: int, part: ContentObject, trace: wiring.Trace) -> ContentObject:
    """Upload B2: persist a numbered part independently of application servers."""
    await store.write_part(wiring.database, video_id, part_number, part)
    trace_event("WRITE", trace, f"part:{video_id}/{part_number}")
    return ContentObject(content="stored")


@router.post("/uploads/{video_id}/complete")
async def complete_multipart_upload(video_id: int, trace: wiring.Trace) -> ContentObject:
    """Upload B2a: assemble persisted upload parts in numeric order."""
    content = await store.assemble_parts(wiring.database, video_id)
    await store.write_object(wiring.database, f"raw/{video_id}", content)
    trace_event("WRITE", trace, f"raw/{video_id} bytes={len(content.content)}")
    return ContentObject(content="complete")


@router.put("/objects/{key:path}")
async def write_processed_object(key: str, content: ContentObject, trace: wiring.Trace) -> ContentObject:
    """Transcoding C6: store an immutable processed artifact at its object key."""
    await store.write_object(wiring.database, key, content)
    trace_event("WRITE", trace, key)
    return ContentObject(content="stored")


@router.get("/objects/{key:path}")
async def read_storage_object(key: str, trace: wiring.Trace) -> ContentObject:
    """Transcoding C1a / streaming A7a: read raw or processed content from origin."""
    content = await store.read_object(wiring.database, key)
    trace_event("READ", trace, key)
    return content


app = wiring.create_app(router)
