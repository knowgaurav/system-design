"""Transcoding Worker (4.1, 6.1, 7.1): dequeue -> read_raw -> encode -> qa -> store -> push_edges -> mark_ready."""

import asyncio

from fastapi import APIRouter

from design_netflix import redis_store, store, wiring
from design_netflix.models import ObjectBatch, QualityVariant, StorageObject, StreamingManifest, TranscodingJob
from design_netflix.settings import CDN_EDGE_URLS, ORIGIN_URL, settings
from design_netflix.tracing import TraceContext, TraceEvent, trace_event, traced_request

SEGMENT_DURATION_SECONDS = 4
SEGMENT_COUNT = 8
VMAF_THRESHOLD = 80.0
ENCODING_LADDER: tuple[tuple[str, int, str, int], ...] = (
    ("480p", 800, "H.264", 4096),
    ("720p", 1500, "H.264", 8192),
    ("1080p", 5000, "H.264", 24576),
    ("4K", 15000, "H.265", 73728),
)

router = APIRouter()


async def consume_transcoding_queue() -> None:
    """Flow 1 worker loop: claim jobs from Redis and execute steps 1.3-1.7."""
    while True:
        envelope = await redis_store.dequeue_transcoding_job(wiring.redis_client)
        if envelope is None:
            continue
        job = envelope.payload
        trace = envelope.trace_context()
        raw_payload = await read_raw_video(job, trace)
        manifest, objects = await encode_video_variants(job.content_id, raw_payload, trace)
        verify_encoded_quality(manifest, trace)
        batch = ObjectBatch(content_id=job.content_id, objects=objects)
        await store_encoded_assets(batch, trace)
        if job.proactive_push:
            await push_segments_to_cdn_edges(batch, trace)
        await mark_content_ready(job.content_id, manifest, trace)


async def read_raw_video(job: TranscodingJob, trace: TraceContext) -> str:
    """Flow 1, step 1.3: read raw master video from origin storage."""
    response = await traced_request(wiring.http_client, "GET", f"{ORIGIN_URL}/objects/{job.raw_key}", trace)
    response.raise_for_status()
    return StorageObject.model_validate(response.json()).payload


async def encode_video_variants(
    content_id: str, raw_payload: str, trace: TraceContext
) -> tuple[StreamingManifest, list[StorageObject]]:
    """Flow 1, step 1.4: split into 4s segments and encode 480p-4K ladder."""
    await asyncio.sleep(settings.encode_delay_ms / 1000)
    seed_char = raw_payload[0] if raw_payload else "N"
    variants: list[QualityVariant] = []
    objects: list[StorageObject] = []
    for resolution, bitrate_kbps, codec, byte_size in ENCODING_LADDER:
        paths = [f"encoded/{content_id}/{resolution}/segment_{index:03d}.ts" for index in range(1, SEGMENT_COUNT + 1)]
        objects.extend(StorageObject(object_key=path, payload=seed_char * byte_size) for path in paths)
        variants.append(
            QualityVariant(resolution=resolution, bitrate_kbps=bitrate_kbps, codec=codec, segment_paths=paths)
        )
    manifest = StreamingManifest(
        content_id=content_id,
        segment_duration_seconds=SEGMENT_DURATION_SECONDS,
        segment_count=SEGMENT_COUNT,
        vmaf_score=92.4,
        variants=variants,
    )
    objects.insert(
        0, StorageObject(object_key=f"encoded/{content_id}/manifest.mpd", payload=manifest.model_dump_json())
    )
    trace_event(TraceEvent.STATE, trace, f"encoded {content_id} (4 variants x {SEGMENT_COUNT}x4s)")
    return manifest, objects


def verify_encoded_quality(manifest: StreamingManifest, trace: TraceContext) -> None:
    """Flow 1, step 1.5: verify VMAF quality threshold and all quality variants."""
    if manifest.vmaf_score < VMAF_THRESHOLD or len(manifest.variants) != len(ENCODING_LADDER):
        raise ValueError(f"QA failed for {manifest.content_id}")
    trace_event(TraceEvent.STATE, trace, f"qa passed {manifest.content_id} (vmaf={manifest.vmaf_score})")


async def store_encoded_assets(batch: ObjectBatch, trace: TraceContext) -> None:
    """Flow 1, step 1.6: persist encoded manifest and segments in origin storage."""
    response = await traced_request(
        wiring.http_client, "PUT", f"{ORIGIN_URL}/objects-batch", trace, json=batch.model_dump()
    )
    response.raise_for_status()


async def push_segments_to_cdn_edges(batch: ObjectBatch, trace: TraceContext) -> None:
    """Flow 1, step 1.6: proactively push popular release segments to Open Connect edges."""
    payload = batch.model_dump()
    for edge_url in CDN_EDGE_URLS:
        response = await traced_request(wiring.http_client, "PUT", f"{edge_url}/cache-batch", trace, json=payload)
        response.raise_for_status()


async def mark_content_ready(content_id: str, manifest: StreamingManifest, trace: TraceContext) -> None:
    """Flow 1, step 1.7: update Content DB status from processing to ready."""
    duration = manifest.segment_duration_seconds * manifest.segment_count
    manifest_url = f"/content/encoded/{content_id}/manifest.mpd"
    await store.mark_content_ready(wiring.database, content_id, manifest_url, duration)
    await redis_store.invalidate_catalog_cache(wiring.redis_client)
    trace_event(TraceEvent.WRITE, trace, f"content:{content_id} status=ready")


app = wiring.create_app(router, background=consume_transcoding_queue)
