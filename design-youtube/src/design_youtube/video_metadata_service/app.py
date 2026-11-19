"""Metadata (3.1/3.2): record_processing_video writes state; read_video_metadata uses cache-aside."""

from fastapi import APIRouter

from design_youtube import store, wiring
from design_youtube.message_queue import read_cached_video
from design_youtube.models import VideoMetadata
from design_youtube.tracing import trace_event

router = APIRouter()


@router.post("/videos")
@router.put("/videos/{video_id}/status")
async def record_processing_video(video: VideoMetadata, trace: wiring.Trace) -> VideoMetadata:
    """Upload B3 / transcoding C7: persist metadata and invalidate its cache."""
    await store.write_video(wiring.database, video)
    await wiring.redis.delete(f"youtube:metadata:{video.video_id}")
    trace_event("WRITE", trace, f"videos:{video.video_id} status={video.status}")
    return video


@router.get("/videos/{video_id}")
async def read_video_metadata(video_id: int, trace: wiring.Trace) -> VideoMetadata:
    """Streaming A2a: read cached metadata or fill it from the Videos table."""
    cached = await read_cached_video(wiring.redis, video_id)
    if cached is not None:
        trace_event("CACHE_HIT", trace, f"metadata:{video_id}")
        return VideoMetadata.model_validate_json(cached)
    trace_event("CACHE_MISS", trace, f"metadata:{video_id}")
    video = await store.read_video(wiring.database, video_id)
    trace_event("READ", trace, f"videos:{video_id}")
    await wiring.redis.set(f"youtube:metadata:{video_id}", video.model_dump_json())
    return video


app = wiring.create_app(router)
