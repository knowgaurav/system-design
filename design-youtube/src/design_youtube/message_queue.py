from typing import cast

from redis.asyncio import Redis

from design_youtube.models import TranscodingJob, VideoMetadata
from design_youtube.tracing import TraceContext, TraceEnvelope, trace_event


async def enqueue_job(redis: Redis, queue: str, payload: TranscodingJob | VideoMetadata, trace: TraceContext) -> None:
    envelope = TraceEnvelope[TranscodingJob | VideoMetadata].wrap(payload, trace)
    await redis.rpush(queue, envelope.model_dump_json())
    trace_event("ENQUEUE", trace, queue)


async def dequeue_job(redis: Redis, queue: str) -> str:
    response = cast(tuple[str, str], await redis.blpop(queue, timeout=0))
    return response[1]


async def read_cached_video(redis: Redis, video_id: int) -> str | None:
    return cast(str | None, await redis.get(f"youtube:metadata:{video_id}"))
