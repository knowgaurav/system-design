"""Comment API: Write API, Database Design, and Stream Playback."""

import asyncio
from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager
from typing import Annotated

import aiosqlite
from fastapi import Depends, FastAPI, HTTPException, Query

from design_live_comments.broker import connect_broker, ping_broker
from design_live_comments.dependencies import CommentResources, get_comment_resources
from design_live_comments.models import Accepted, CommentRequest, Cursor, Health, HistoryPage
from design_live_comments.settings import INGEST_STREAM, Settings
from design_live_comments.storage import CommentStore
from design_live_comments.tracing import (
    TraceContext,
    TraceEvent,
    TraceMiddleware,
    configure_tracing,
    get_trace_context,
    trace_event,
)


@asynccontextmanager
async def lifespan(application: FastAPI) -> AsyncGenerator[None]:
    settings = Settings()
    configure_tracing("comments", settings.instance_id)
    async with (
        aiosqlite.connect(settings.database) as connection,
        connect_broker(settings.redis_url) as broker,
    ):
        store = CommentStore(connection)
        await store.initialize()
        await ping_broker(broker)
        application.state.resources = CommentResources(store, broker, asyncio.Lock())
        yield


app = FastAPI(lifespan=lifespan)
app.add_middleware(TraceMiddleware)
type Resources = Annotated[CommentResources, Depends(get_comment_resources)]
type RequestTrace = Annotated[TraceContext, Depends(get_trace_context)]


@app.get("/health")
async def health(resources: Resources) -> Health:
    await ping_broker(resources.broker)
    return Health()


@app.post("/v1/streams/{stream_id}/comments", status_code=202)
async def post_comment(
    stream_id: str, request: CommentRequest, resources: Resources, trace: RequestTrace
) -> Accepted:
    async with resources.write_lock:
        envelope = await resources.store.append(stream_id, request, trace)
        trace_event(
            TraceEvent.WRITE,
            trace,
            f"comments stream={stream_id}",
            comment_id=envelope.payload.comment_id,
        )
        await resources.broker.xadd(INGEST_STREAM, {"envelope": envelope.model_dump_json()})
        trace_event(TraceEvent.PUBLISH, trace, INGEST_STREAM)
    return Accepted(comment=envelope.payload, cursor=Cursor.for_comment(envelope.payload).encode())


@app.get("/v1/streams/{stream_id}/comments")
async def read_comments(
    stream_id: str,
    resources: Resources,
    trace: RequestTrace,
    after: str = "0",
    through: str | None = None,
    pagination_token: str | None = None,
    start_time: Annotated[float | None, Query(ge=0, le=1e9)] = None,
    duration: Annotated[float, Query(gt=0, le=3600)] = 180,
    limit: Annotated[int, Query(ge=1, le=100)] = 20,
) -> HistoryPage:
    try:
        start_ms = round(start_time * 1000) if start_time is not None else None
        end_ms = round((start_time + duration) * 1000) if start_time is not None else None
        raw_cursor = pagination_token or after
        cursor = (
            Cursor(stream_id=stream_id)
            if raw_cursor == "0"
            else Cursor.decode(raw_cursor, stream_id)
        )
        if pagination_token and (cursor.start_ms, cursor.end_ms) != (start_ms, end_ms):
            raise ValueError("pagination token belongs to another time window")
        upper = Cursor.decode(through, stream_id) if through else None
        async with resources.write_lock:
            page = await resources.store.page(stream_id, cursor, upper, start_ms, end_ms, limit)
    except ValueError as error:
        raise HTTPException(status_code=400, detail=str(error)) from error
    trace_event(TraceEvent.READ, trace, f"comments stream={stream_id}", count=len(page.comments))
    return page
