"""Observe indexing lag, popularity ranking, and replacement of old term postings."""

import asyncio

import httpx
from search import search_videos, update_video_metadata, wait_searchable
from upload import upload_video

from design_youtube.tracing import configure_tracing, new_trace, print_trace


async def main() -> None:
    configure_tracing("searcher", "demo")
    trace = new_trace(sampled=True)
    query = f"index{trace.trace_id}"
    async with httpx.AsyncClient(timeout=30) as client:
        first = await upload_video(client, f"{query} oldest", trace)
        before = await search_videos(client, query, trace)
        await wait_searchable(client, query, first.video_id, trace)
        second = await upload_video(client, f"{query} popular", new_trace())
        second.view_count = 100
        await update_video_metadata(client, second, trace)
        ranked = await wait_searchable(client, query, second.video_id, trace, minimum_views=100)
        assert ranked[0].video_id == second.video_id
        second.title = f"renamed{trace.trace_id}"
        second.tags = []
        await update_video_metadata(client, second, trace)
        await wait_searchable(client, second.title, second.video_id, trace)
        assert [video.video_id for video in await search_videos(client, query, trace)] == [first.video_id]
        print(f"Initially visible={len(before)}; ranked popular video first; old postings removed after update")
    print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
