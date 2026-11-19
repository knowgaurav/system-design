"""Metadata (3.1/3.2): record_processing_video, publish_video_update, read_video_metadata."""

from fastapi import APIRouter

from design_youtube import store, wiring
from design_youtube.message_queue import enqueue_job
from design_youtube.models import VideoMetadata, VideoStatus
from design_youtube.tracing import trace_event

router = APIRouter()


@router.post("/videos")
@router.put("/videos/{video_id}/status")
async def record_processing_video(video: VideoMetadata, trace: wiring.Trace) -> VideoMetadata:
    """Upload B3 / transcoding C7: persist metadata and trigger asynchronous indexing."""
    await store.write_video(wiring.database, video)
    trace_event("WRITE", trace, f"videos:{video.video_id} status={video.status}")
    await publish_video_update(video, trace)
    return video


async def publish_video_update(video: VideoMetadata, trace: wiring.Trace) -> None:
    """Search D1: asynchronously publish live metadata for the inverted index."""
    if video.status == VideoStatus.LIVE:
        await enqueue_job(wiring.redis, "youtube:video_updates", video, trace)


@router.get("/videos/{video_id}")
async def read_video_metadata(video_id: int, trace: wiring.Trace) -> VideoMetadata:
    """Streaming A2a: read the video's current metadata from the Videos table."""
    video = await store.read_video(wiring.database, video_id)
    trace_event("READ", trace, f"videos:{video_id}")
    return video


app = wiring.create_app(router)
