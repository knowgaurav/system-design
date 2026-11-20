"""Async Python viewers and producers used by the runnable learning clients."""

import asyncio
from collections.abc import AsyncGenerator, AsyncIterator
from contextlib import asynccontextmanager
from dataclasses import dataclass

import httpx
from pydantic import BaseModel

from design_live_comments.models import (
    Accepted,
    Comment,
    CommentRequest,
    DeliveryBatch,
    HistoryPage,
)
from design_live_comments.tracing import (
    TraceContext,
    TraceEnvelope,
    TraceEvent,
    new_trace,
    trace_event,
    trace_headers,
    traced_request,
)


class SSEFrame(BaseModel):
    event: str
    body: str
    cursor: str | None = None


@dataclass(slots=True)
class ViewerStream:
    lines: AsyncIterator[str]
    trace: TraceContext
    cursor: str | None = None
    frames: int = 0

    async def next_frame(self) -> SSEFrame:
        event, cursor = "message", None
        payload: list[str] = []
        async for line in self.lines:
            if not line and payload:
                self.cursor = cursor or self.cursor
                return SSEFrame(event=event, body="\n".join(payload), cursor=cursor)
            if line.startswith("event:"):
                event = line[6:].strip()
            elif line.startswith("id:"):
                cursor = line[3:].strip()
            elif line.startswith("data:"):
                payload.append(line[5:].lstrip())
        raise EOFError("SSE connection ended")

    async def comments(self, count: int) -> list[TraceEnvelope[Comment]]:
        comments: list[TraceEnvelope[Comment]] = []
        async with asyncio.timeout(15):
            while len(comments) < count:
                frame = await self.next_frame()
                if frame.event == "reconnect":
                    raise RuntimeError(frame.body)
                if frame.event != "comments":
                    continue
                self.frames += 1
                batch = DeliveryBatch.model_validate_json(frame.body)
                for envelope in batch.comments:
                    trace_event(TraceEvent.CONSUME, envelope.trace_context(), "client received SSE")
                comments.extend(batch.comments)
        return comments


@asynccontextmanager
async def connect_viewer(
    http: httpx.AsyncClient,
    port: int,
    stream_id: str,
    after: str | None = None,
    sampled: bool = True,
) -> AsyncGenerator[ViewerStream]:
    trace = new_trace(sampled=sampled)
    headers = trace_headers(trace)
    if after is not None:
        headers["Last-Event-ID"] = after
    url = f"http://127.0.0.1:{port}/v1/streams/{stream_id}/comments/subscribe"
    trace_event(TraceEvent.CALL, trace, f"SSE {url}")
    async with http.stream("GET", url, headers=headers) as response:
        response.raise_for_status()
        viewer = ViewerStream(response.aiter_lines(), trace)
        ready = await viewer.next_frame()
        if ready.event != "ready":
            raise RuntimeError(f"SSE did not become ready: {ready.body}")
        yield viewer


async def post(
    http: httpx.AsyncClient, stream_id: str, text: str, sampled: bool = True
) -> tuple[Accepted, TraceContext]:
    trace = new_trace(sampled=sampled)
    request = CommentRequest(user_id="user-1", username="Alice", text=text)
    response = await traced_request(
        http,
        "POST",
        f"http://127.0.0.1:8000/v1/streams/{stream_id}/comments",
        trace,
        json=request.model_dump(),
    )
    response.raise_for_status()
    return Accepted.model_validate_json(response.content), trace


async def history(
    http: httpx.AsyncClient, stream_id: str, params: dict[str, str] | None = None
) -> tuple[HistoryPage, TraceContext]:
    trace = new_trace(sampled=True)
    response = await traced_request(
        http,
        "GET",
        f"http://127.0.0.1:8000/v1/streams/{stream_id}/comments",
        trace,
        params=params or {},
    )
    response.raise_for_status()
    return HistoryPage.model_validate_json(response.content), trace
