from typing import Any, cast

from redis.asyncio import Redis

from design_netflix.models import TranscodingJob
from design_netflix.tracing import TraceContext, TraceEnvelope, TraceEvent, trace_event

TRANSCODING_QUEUE_KEY = "netflix:transcoding"


async def enqueue_transcoding_job(redis_client: Redis, job: TranscodingJob, trace_context: TraceContext) -> None:
    envelope = TraceEnvelope[TranscodingJob].wrap(job, trace_context)
    client: Any = redis_client
    await client.rpush(TRANSCODING_QUEUE_KEY, envelope.model_dump_json())
    trace_event(TraceEvent.ENQUEUE, trace_context, f"{TRANSCODING_QUEUE_KEY} ({job.content_id})")


async def dequeue_transcoding_job(redis_client: Redis) -> TraceEnvelope[TranscodingJob] | None:
    client: Any = redis_client
    item = cast(tuple[str, str] | None, await client.blpop([TRANSCODING_QUEUE_KEY], timeout=1))
    if item is None:
        return None
    envelope = TraceEnvelope[TranscodingJob].model_validate_json(item[1])
    trace_event(
        TraceEvent.DEQUEUE, envelope.trace_context(), f"{TRANSCODING_QUEUE_KEY} ({envelope.payload.content_id})"
    )
    return envelope
