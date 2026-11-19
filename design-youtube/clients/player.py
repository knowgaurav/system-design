"""Manifest-driven player with a logical bandwidth/buffer model (chapter 6.2)."""

import time
from dataclasses import dataclass, field

import httpx

from design_youtube.models import ContentObject, Rendition, StreamingManifest, VideoMetadata
from design_youtube.tracing import TraceContext, trace_event, traced_request


@dataclass
class Playback:
    buffer_seconds: float = 0
    stall_seconds: float = 0
    elapsed_seconds: float = 0
    throughput: float = 100000
    bitrates: list[int] = field(default_factory=list[int])


async def download_manifest(client: httpx.AsyncClient, video: VideoMetadata, trace: TraceContext) -> StreamingManifest:
    response = await traced_request(client, "GET", video.manifest_url, trace)
    response.raise_for_status()
    content = ContentObject.model_validate_json(response.content)
    return StreamingManifest.model_validate_json(content.content)


def select_bitrate(manifest: StreamingManifest, playback: Playback, fixed: bool = False) -> Rendition:
    if fixed:
        return manifest.renditions[-1]
    selected = manifest.renditions[0]
    for rendition in manifest.renditions:
        if rendition.bitrate <= playback.throughput * 0.8 and playback.buffer_seconds >= 2:
            selected = rendition
    return selected


async def download_video_segment(
    client: httpx.AsyncClient, url: str, trace: TraceContext, cache: bool = True
) -> httpx.Response:
    response = await traced_request(client, "GET", url, trace, params={"cache": str(cache).lower()})
    response.raise_for_status()
    return response


def update_player_buffer(
    playback: Playback, media_bytes: int, bandwidth: int, http_seconds: float, duration: float
) -> None:
    download_seconds = http_seconds + media_bytes * 8 / bandwidth
    playback.stall_seconds += max(0, download_seconds - playback.buffer_seconds)
    playback.buffer_seconds = max(0, playback.buffer_seconds - download_seconds) + duration
    playback.elapsed_seconds += download_seconds
    playback.throughput = media_bytes * 8 / download_seconds


def seek_video_segment(seconds: float, manifest: StreamingManifest) -> int:
    return int(seconds // manifest.segment_seconds)


async def play_video(
    client: httpx.AsyncClient,
    manifest: StreamingManifest,
    edge: str,
    trace: TraceContext,
    bandwidths: list[int],
    fixed: bool = False,
) -> Playback:
    playback = Playback()
    for number, bandwidth in enumerate(bandwidths):
        rendition = select_bitrate(manifest, playback, fixed)
        started = time.perf_counter_ns()
        response = await download_video_segment(client, f"{edge}/{rendition.segment_urls[number]}", trace)
        http_seconds = (time.perf_counter_ns() - started) / 1e9
        content = ContentObject.model_validate_json(response.content)
        update_player_buffer(playback, len(content.content), bandwidth, http_seconds, manifest.segment_seconds)
        playback.bitrates.append(rendition.bitrate)
        trace_event(
            "STATE",
            trace,
            f"segment={number} {rendition.resolution} buffer={playback.buffer_seconds:.2f}s",
            throughput_bps=playback.throughput,
            stall_seconds=playback.stall_seconds,
        )
    return playback
