"""Search query and eventual-index visibility helpers."""

import asyncio

import httpx
from pydantic import TypeAdapter

from design_youtube.models import VideoMetadata
from design_youtube.settings import GATEWAY, METADATA
from design_youtube.tracing import TraceContext, traced_request


async def search_videos(client: httpx.AsyncClient, query: str, trace: TraceContext) -> list[VideoMetadata]:
    response = await traced_request(client, "GET", f"{GATEWAY}/search", trace, params={"query": query})
    response.raise_for_status()
    return TypeAdapter(list[VideoMetadata]).validate_json(response.content)


async def update_video_metadata(client: httpx.AsyncClient, video: VideoMetadata, trace: TraceContext) -> None:
    response = await traced_request(
        client, "PUT", f"{METADATA}/videos/{video.video_id}/status", trace, json=video.model_dump()
    )
    response.raise_for_status()


async def wait_searchable(
    client: httpx.AsyncClient, query: str, expected_id: int, trace: TraceContext, minimum_views: int = 0
) -> list[VideoMetadata]:
    async with asyncio.timeout(15):
        while True:
            videos = await search_videos(client, query, trace)
            matching = [video for video in videos if video.video_id == expected_id]
            if matching and matching[0].view_count >= minimum_views:
                return videos
            await asyncio.sleep(0.05)
