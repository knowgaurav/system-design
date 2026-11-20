"""Upload Service (4.1): upload_raw_video, store_raw_video, record_processing_content, enqueue_transcoding_job."""

from fastapi import APIRouter, HTTPException, status

from design_netflix import redis_store, store, wiring
from design_netflix.models import ContentMetadata, ContentStatus, StorageObject, TranscodingJob, UploadRequest
from design_netflix.settings import ORIGIN_URL
from design_netflix.tracing import TraceContext, TraceEvent, trace_event, traced_request

router = APIRouter()


@router.post("/ingest/upload", status_code=status.HTTP_202_ACCEPTED)
async def upload_raw_video(upload: UploadRequest, trace: wiring.Trace) -> ContentMetadata:
    """Flow 1, step 1.1: accept partner upload, store raw file, and enqueue transcoding."""
    raw_key = f"raw/{upload.content_id}.raw"
    await store_raw_video(raw_key, upload.raw_payload, trace)
    metadata = await record_processing_content(upload, trace)
    await enqueue_transcoding_job(upload, raw_key, trace)
    return metadata


async def store_raw_video(raw_key: str, raw_payload: str, trace: TraceContext) -> None:
    """Flow 1, step 1.1: store raw video payload in temporary origin storage."""
    body = StorageObject(object_key=raw_key, payload=raw_payload).model_dump()
    response = await traced_request(wiring.http_client, "PUT", f"{ORIGIN_URL}/objects/{raw_key}", trace, json=body)
    response.raise_for_status()


async def record_processing_content(upload: UploadRequest, trace: TraceContext) -> ContentMetadata:
    """Flow 1, step 1.2: record content title in Content DB with status=processing."""
    metadata = ContentMetadata(
        content_id=upload.content_id,
        title=upload.title,
        genre=upload.genre,
        maturity_rating=upload.maturity_rating,
        available_regions=upload.available_regions,
        status=ContentStatus.PROCESSING,
        popularity=upload.popularity,
    )
    await store.upsert_content(wiring.database, metadata)
    trace_event(TraceEvent.WRITE, trace, f"content:{upload.content_id} status=processing")
    return metadata


async def enqueue_transcoding_job(upload: UploadRequest, raw_key: str, trace: TraceContext) -> None:
    """Flow 1, step 1.2: push transcoding job onto Redis job queue."""
    job = TranscodingJob(content_id=upload.content_id, raw_key=raw_key, proactive_push=upload.proactive_push)
    await redis_store.enqueue_transcoding_job(wiring.redis_client, job, trace)


@router.get("/ingest/{content_id}")
async def read_content_status(content_id: str, trace: wiring.Trace) -> ContentMetadata:
    """Flow 1 status check: inspect current content status in Content DB."""
    metadata = await store.read_content(wiring.database, content_id)
    if metadata is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Unknown content {content_id}")
    trace_event(TraceEvent.READ, trace, f"content:{content_id} status={metadata.status}")
    return metadata


app = wiring.create_app(router)
