"""Last-Event-ID: catch up through another gateway using SQLite history."""

import asyncio
from uuid import uuid4

import httpx

from design_live_comments.client import connect_viewer, post
from design_live_comments.tracing import configure_tracing, print_trace


async def main() -> None:
    configure_tracing("client", "reconnect")
    stream_id = "reconnect-" + uuid4().hex[:8]
    async with httpx.AsyncClient(timeout=15) as http:
        async with connect_viewer(http, 8101, stream_id) as viewer:
            await post(http, stream_id, "Received before disconnect")
            await viewer.comments(1)
            checkpoint = viewer.cursor
        expected: list[str] = []
        for comment_index in range(3):
            accepted, _ = await post(http, stream_id, f"Offline comment {comment_index + 1}")
            expected.append(accepted.comment.comment_id)
        async with connect_viewer(http, 8103, stream_id, checkpoint) as recovered:
            comments = await recovered.comments(3)
            actual = [envelope.payload.comment_id for envelope in comments]
            assert actual == expected
            print(f"Reconnected US -> EU: recovered {len(actual)} offline comments, no duplicates.")
            await post(http, stream_id, "Live delivery after replay")
            assert len(await recovered.comments(1)) == 1
            print_trace(recovered.trace.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
