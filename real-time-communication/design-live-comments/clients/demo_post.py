"""Write API: inspect the durable comment and real Redis Stream entry."""

import asyncio
from typing import cast
from uuid import uuid4

import httpx

from design_live_comments.broker import connect_broker
from design_live_comments.client import history, post
from design_live_comments.models import Comment
from design_live_comments.settings import INGEST_STREAM, Settings
from design_live_comments.tracing import TraceEnvelope, configure_tracing, print_trace


async def main() -> None:
    configure_tracing("client", "post")
    stream_id = "post-" + uuid4().hex[:8]
    async with httpx.AsyncClient(timeout=15) as http:
        accepted, trace = await post(http, stream_id, "GOAL! A real network hop.")
        page, _ = await history(http, stream_id)
        assert page.comments[0].payload.comment_id == accepted.comment.comment_id
        async with connect_broker(Settings().redis_url) as broker:
            entries = cast(
                list[tuple[str, dict[str, str]]], await broker.xrevrange(INGEST_STREAM, count=1)
            )
            envelope = TraceEnvelope[Comment].model_validate_json(entries[0][1]["envelope"])
            assert envelope.trace_id == trace.trace_id
        print(
            f"Stored comment {accepted.comment.comment_id} in prototype.db; Redis entry {entries[0][0]}"
        )
        await asyncio.sleep(0.1)
        print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
