"""Regional relay: Geo-Distributed Gateways and Tiered Fanout."""

import asyncio
from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager, suppress
from typing import cast

from fastapi import FastAPI, HTTPException
from redis.asyncio import Redis

from design_live_comments.broker import connect_broker, ping_broker, publish
from design_live_comments.models import Comment, Health
from design_live_comments.settings import INGEST_STREAM, Settings
from design_live_comments.tracing import (
    TraceEnvelope,
    TraceEvent,
    TraceMiddleware,
    configure_tracing,
    new_trace,
    trace_event,
)

type StreamEntries = list[tuple[str, list[tuple[str, dict[str, str]]]]]


async def relay_comments(broker: Redis, settings: Settings) -> None:
    position = "0-0"
    trace_event(TraceEvent.STATE, new_trace(), f"region={settings.region} read from {position}")
    while True:
        streams = cast(
            StreamEntries, await broker.xread({INGEST_STREAM: position}, count=100, block=500)
        )
        for _, entries in streams:
            for entry_id, fields in entries:
                envelope = TraceEnvelope[Comment].model_validate_json(fields["envelope"])
                trace = envelope.trace_context()
                trace_event(TraceEvent.CONSUME, trace, f"{INGEST_STREAM} region={settings.region}")
                if settings.relay_delay_ms:
                    await asyncio.sleep(settings.relay_delay_ms / 1000)
                channel = f"comments:{settings.region}:{envelope.payload.stream_id}"
                await publish(broker, channel, envelope.model_dump_json())
                trace_event(TraceEvent.PUBLISH, trace, channel)
                position = entry_id


@asynccontextmanager
async def lifespan(application: FastAPI) -> AsyncGenerator[None]:
    settings = Settings()
    configure_tracing("relay", settings.instance_id)
    async with connect_broker(settings.redis_url) as broker:
        await ping_broker(broker)
        task = asyncio.create_task(relay_comments(broker, settings))
        application.state.broker = broker
        application.state.relay_task = task
        yield
        task.cancel()
        with suppress(asyncio.CancelledError):
            await task


app = FastAPI(lifespan=lifespan)
app.add_middleware(TraceMiddleware)


@app.get("/health")
async def health() -> Health:
    broker = cast(Redis, app.state.broker)
    task = cast(asyncio.Task[None], app.state.relay_task)
    if task.done():
        raise HTTPException(status_code=503, detail="relay task stopped")
    await ping_broker(broker)
    return Health()
