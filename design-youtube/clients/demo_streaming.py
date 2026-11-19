"""See origin misses, independent edge warmth, adaptive quality, and a seek."""

import asyncio

import httpx
from player import download_manifest, download_video_segment, play_video, seek_video_segment
from upload import read_video, upload_video

from design_youtube.models import StreamingManifest
from design_youtube.tracing import TraceContext, configure_tracing, new_trace, print_trace


async def verify_edge_caches(client: httpx.AsyncClient, manifest: StreamingManifest, trace: TraceContext) -> None:
    path = manifest.renditions[0].segment_urls[0]
    first = await download_video_segment(client, f"http://127.0.0.1:8500/{path}", trace)
    repeat = await download_video_segment(client, f"http://127.0.0.1:8500/{path}", trace)
    other = await download_video_segment(client, f"http://127.0.0.1:8501/{path}", trace)
    assert [first.headers["x-cache"], repeat.headers["x-cache"], other.headers["x-cache"]] == ["MISS", "HIT", "MISS"]


async def start_playback() -> None:
    configure_tracing("player", "demo")
    async with httpx.AsyncClient(timeout=30) as client:
        video = await upload_video(client, "Streaming and independent edges", new_trace())
        trace = new_trace(sampled=True)
        video = await read_video(client, video.video_id, trace)
        manifest = await download_manifest(client, video, trace)
        await verify_edge_caches(client, manifest, trace)
        playback = await play_video(
            client,
            manifest,
            "http://127.0.0.1:8500",
            trace,
            [180000, 180000, 1200000, 1200000, 1200000, 90000, 90000, 90000],
        )
        assert max(playback.bitrates) > playback.bitrates[-1]
        segment = seek_video_segment(12, manifest)
        await download_video_segment(
            client, f"http://127.0.0.1:8500/{manifest.renditions[0].segment_urls[segment]}", trace
        )
        print(f"Independent edges: MISS/HIT/MISS; seek(12s) -> segment {segment}; chosen bitrates: {playback.bitrates}")
    print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(start_playback())
