"""Stream Playback: page a time window, pause the clock, then seek."""

import asyncio
from uuid import uuid4

import httpx

from design_live_comments.client import history, post
from design_live_comments.tracing import TraceEvent, configure_tracing, print_trace, trace_event


async def main() -> None:
    configure_tracing("client", "playback")
    stream_id = "playback-" + uuid4().hex[:8]
    async with httpx.AsyncClient(timeout=15) as http:
        for comment_index in range(3):
            await post(http, stream_id, f"Recorded comment {comment_index + 1}")
            await asyncio.sleep(0.08)
        params = {"start_time": "0", "duration": "3", "limit": "2"}
        position_ms = 0
        page, trace = await history(http, stream_id, params)
        while True:
            print(
                f"Playback page: {len(page.comments)} comments; more={page.next_pagination_token is not None}"
            )
            for envelope in page.comments:
                comment = envelope.payload
                await asyncio.sleep(max(0, comment.offset_ms - position_ms) / 4000)
                position_ms = comment.offset_ms
                print(f"  player={position_ms}ms -> {comment.text}")
            if page.next_pagination_token is None:
                break
            trace_event(TraceEvent.STATE, trace, f"paused at {position_ms}ms")
            await asyncio.sleep(0.05)
            print(f"Paused/resumed: player clock remained at {position_ms}ms")
            params["pagination_token"] = page.next_pagination_token
            page, _ = await history(http, stream_id, params)
        sought, _ = await history(
            http, stream_id, {"start_time": str(position_ms / 1000), "duration": "1"}
        )
        assert len(sought.comments) == 1
        print(f"Seek to {position_ms}ms fetched only the final comment.")
        print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
