"""Receiving a Comment: one publish, two regions, three gateway processes."""

import asyncio
from contextlib import AsyncExitStack
from uuid import uuid4

import httpx

from design_live_comments.client import connect_viewer, post
from design_live_comments.models import GatewayStats
from design_live_comments.tracing import configure_tracing, print_trace


async def main() -> None:
    configure_tracing("client", "fanout")
    stream_id = "fanout-" + uuid4().hex[:8]
    async with httpx.AsyncClient(timeout=15) as http, AsyncExitStack() as stack:
        viewers = [
            await stack.enter_async_context(connect_viewer(http, port, stream_id))
            for port in (8101, 8101, 8102, 8102, 8103, 8103)
        ]
        unrelated = await stack.enter_async_context(
            connect_viewer(http, 8103, stream_id + "-other")
        )
        _, trace = await post(
            http, stream_id, "Shared topics, not one upstream subscription per viewer."
        )
        await post(http, stream_id, "Batch comment two")
        await post(http, stream_id, "Batch comment three")
        await post(http, stream_id + "-other", "Only the unrelated viewer sees this.")
        for viewer_index, viewer in enumerate(viewers, start=1):
            comments = await viewer.comments(3)
            assert len({envelope.payload.comment_id for envelope in comments}) == 3
            print(
                f"Viewer {viewer_index}: {len(comments)} comments in {viewer.frames} SSE frame(s)"
            )
        assert (await unrelated.comments(1))[0].payload.stream_id != stream_id
        for port in (8101, 8102, 8103):
            response = await http.get(f"http://127.0.0.1:{port}/stats")
            stats = GatewayStats.model_validate_json(response.content)
            print(
                f"{stats.instance}: {stats.connections} viewers, {stats.topics} upstream topic(s)"
            )
        print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
