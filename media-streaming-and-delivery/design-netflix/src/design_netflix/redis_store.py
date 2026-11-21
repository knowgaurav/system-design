import json
from typing import Any, cast

from redis.asyncio import Redis

from design_netflix.models import ContentMetadata, TranscodingJob
from design_netflix.tracing import TraceContext, TraceEnvelope, TraceEvent, trace_event

TRANSCODING_QUEUE_KEY = "netflix:transcoding"
READY_IDS_CACHE_KEY = "content:ready_ids"
CONTENT_META_PREFIX = "content:meta:"
CATALOG_CACHE_TTL_SECONDS = 300


def _raw(redis_client: Redis) -> Any:
    return redis_client


async def enqueue_transcoding_job(redis_client: Redis, job: TranscodingJob, trace_context: TraceContext) -> None:
    envelope = TraceEnvelope[TranscodingJob].wrap(job, trace_context)
    await _raw(redis_client).rpush(TRANSCODING_QUEUE_KEY, envelope.model_dump_json())
    trace_event(TraceEvent.ENQUEUE, trace_context, f"{TRANSCODING_QUEUE_KEY} ({job.content_id})")


async def dequeue_transcoding_job(redis_client: Redis) -> TraceEnvelope[TranscodingJob] | None:
    item = cast(tuple[str, str] | None, await _raw(redis_client).blpop([TRANSCODING_QUEUE_KEY], timeout=1))
    if item is None:
        return None
    envelope = TraceEnvelope[TranscodingJob].model_validate_json(item[1])
    trace_event(
        TraceEvent.DEQUEUE, envelope.trace_context(), f"{TRANSCODING_QUEUE_KEY} ({envelope.payload.content_id})"
    )
    return envelope


async def get_cached_catalog(redis_client: Redis) -> dict[str, ContentMetadata] | None:
    raw_ids = cast(str | None, await _raw(redis_client).get(READY_IDS_CACHE_KEY))
    if raw_ids is None:
        return None
    content_ids = cast(list[str], json.loads(raw_ids))
    if not content_ids:
        return {}
    keys = [f"{CONTENT_META_PREFIX}{content_id}" for content_id in content_ids]
    values = cast(list[str | None], await _raw(redis_client).mget(keys))
    if any(value is None for value in values):
        return None
    catalog: dict[str, ContentMetadata] = {}
    for raw_item in values:
        if raw_item is not None:
            item = ContentMetadata.model_validate_json(raw_item)
            catalog[item.content_id] = item
    return catalog


async def cache_catalog(redis_client: Redis, items: list[ContentMetadata]) -> None:
    for item in items:
        await _raw(redis_client).set(
            f"{CONTENT_META_PREFIX}{item.content_id}", item.model_dump_json(), ex=CATALOG_CACHE_TTL_SECONDS
        )
    ids_json = json.dumps([item.content_id for item in items])
    await _raw(redis_client).set(READY_IDS_CACHE_KEY, ids_json, ex=CATALOG_CACHE_TTL_SECONDS)


async def invalidate_catalog_cache(redis_client: Redis) -> None:
    await _raw(redis_client).delete(READY_IDS_CACHE_KEY)
