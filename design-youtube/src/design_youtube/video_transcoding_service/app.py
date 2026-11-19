"""Transcoding (6.1): dequeue, download, decode, encode, segment, thumbnail, store, publish live."""

import asyncio

from fastapi import APIRouter

from design_youtube import wiring
from design_youtube.message_queue import dequeue_job
from design_youtube.models import (
    ContentObject,
    Rendition,
    StreamingManifest,
    TranscodingJob,
    VideoMetadata,
    VideoStatus,
)
from design_youtube.settings import METADATA, STORAGE, settings
from design_youtube.tracing import TraceContext, TraceEnvelope, trace_event, traced_request


async def dequeue_transcoding_job() -> None:
    """Transcoding C1: let competing workers take different queued video jobs."""
    while True:
        envelope = TraceEnvelope[TranscodingJob].model_validate_json(
            await dequeue_job(wiring.redis, "youtube:transcoding")
        )
        trace = envelope.trace_context()
        job = envelope.payload
        trace_event("DEQUEUE", trace, f"video={job.video_id}")
        raw_video = await download_raw_video(job, trace)
        source_segments = decode_raw_video(raw_video, trace)
        renditions = await encode_video_resolutions(job, source_segments, trace)
        artifacts = generate_streaming_segments(job, renditions, trace)
        artifacts["thumbnail"] = generate_video_thumbnail(trace)
        await store_transcoded_files(job, artifacts, trace)
        await update_video_status(job, trace)


async def download_raw_video(job: TranscodingJob, trace: TraceContext) -> ContentObject:
    """Transcoding C1a: fetch the assembled raw video over HTTP."""
    response = await traced_request(wiring.http_client, "GET", job.raw_file_url, trace)
    response.raise_for_status()
    return ContentObject.model_validate_json(response.content)


def decode_raw_video(raw: ContentObject, trace: TraceContext) -> list[str]:
    """Transcoding C2: simulate decoding into eight independent source segments."""
    width = len(raw.content) // 8
    trace_event("STATE", trace, "decode raw into 8 source segments")
    return [raw.content[offset : offset + width] for offset in range(0, len(raw.content), width)]


async def encode_video_resolutions(job: TranscodingJob, source: list[str], trace: TraceContext) -> dict[str, list[str]]:
    """Transcoding C3: simulate bitrate-proportional encoding for four resolutions."""
    renditions: dict[str, list[str]] = {}
    for tier, resolution in enumerate(job.target_resolutions):
        await asyncio.sleep(settings.encoding_delay * len(source))
        renditions[resolution] = [segment[:16384] * (2**tier) for segment in source]
    trace_event("STATE", trace, "encoded 240p/480p/720p/1080p (simulated)")
    return renditions


def generate_streaming_segments(
    job: TranscodingJob, renditions: dict[str, list[str]], trace: TraceContext
) -> dict[str, ContentObject]:
    """Transcoding C4: create numbered rendition objects for two-second segments."""
    artifacts: dict[str, ContentObject] = {}
    manifest = StreamingManifest(renditions=[])
    for tier, (resolution, segments) in enumerate(renditions.items()):
        paths = [f"videos/{job.video_id}/{resolution}/segment_{number}" for number in range(len(segments))]
        manifest.renditions.append(Rendition(resolution=resolution, bitrate=65536 * (2**tier), segment_urls=paths))
        for number, content in enumerate(segments):
            artifacts[f"{resolution}/segment_{number}"] = ContentObject(content=content)
    artifacts["manifest"] = ContentObject(content=manifest.model_dump_json())
    trace_event("STATE", trace, f"segments={len(artifacts)} duration=2s")
    return artifacts


def generate_video_thumbnail(trace: TraceContext) -> ContentObject:
    """Transcoding C5: create a clearly labeled placeholder thumbnail."""
    trace_event("STATE", trace, "generated placeholder thumbnail")
    return ContentObject(content="SIMULATED THUMBNAIL")


async def store_transcoded_files(job: TranscodingJob, artifacts: dict[str, ContentObject], trace: TraceContext) -> None:
    """Transcoding C6: store all artifacts before publishing live state."""
    for key, content in artifacts.items():
        response = await traced_request(
            wiring.http_client,
            "PUT",
            f"{STORAGE}/objects/videos/{job.video_id}/{key}",
            trace,
            json=content.model_dump(),
        )
        response.raise_for_status()


async def update_video_status(job: TranscodingJob, trace: TraceContext) -> None:
    """Transcoding C7: update metadata only after processed artifacts are stored."""
    response = await traced_request(wiring.http_client, "GET", f"{METADATA}/videos/{job.video_id}", trace)
    video = VideoMetadata.model_validate_json(response.content)
    video.status = VideoStatus.LIVE
    video.thumbnail_url = f"http://127.0.0.1:8500/videos/{job.video_id}/thumbnail"
    video.manifest_url = f"http://127.0.0.1:8500/videos/{job.video_id}/manifest"
    video.resolution_urls = dict.fromkeys(job.target_resolutions, video.manifest_url)
    response = await traced_request(
        wiring.http_client, "PUT", f"{METADATA}/videos/{job.video_id}/status", trace, json=video.model_dump()
    )
    response.raise_for_status()
    trace_event("STATE", trace, f"video={job.video_id} processing -> live")


app = wiring.create_app(APIRouter(), dequeue_transcoding_job)
