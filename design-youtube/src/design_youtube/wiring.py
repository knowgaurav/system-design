import asyncio
from collections.abc import AsyncGenerator, Callable, Coroutine
from contextlib import AsyncExitStack, asynccontextmanager
from typing import Annotated

import aiosqlite
import httpx
from fastapi import APIRouter, Depends, FastAPI
from redis.asyncio import Redis

from design_youtube.settings import settings
from design_youtube.store import SCHEMA
from design_youtube.tracing import TraceContext, TraceMiddleware, configure_tracing, get_trace_context

Trace = Annotated[TraceContext, Depends(get_trace_context)]
http_client: httpx.AsyncClient
redis: Redis
database: aiosqlite.Connection
consumer: Callable[[], Coroutine[object, object, None]] | None = None
consumer_task: asyncio.Task[None] | None = None


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None]:
    global http_client, redis, database, consumer_task
    configure_tracing(settings.service, settings.instance_id)
    async with AsyncExitStack() as stack:
        http_client = await stack.enter_async_context(httpx.AsyncClient(timeout=30))
        redis = Redis(host="127.0.0.1", port=settings.redis_port, decode_responses=True, socket_timeout=None)
        stack.push_async_callback(redis.aclose)
        if settings.service in {"storage", "metadata"}:
            database = await stack.enter_async_context(aiosqlite.connect(f"{settings.service}.db"))
            await database.executescript(SCHEMA)
        async with asyncio.TaskGroup() as group:
            if consumer is not None:
                consumer_task = group.create_task(consumer())
            yield
            if consumer_task is not None:
                consumer_task.cancel()


async def health() -> dict[str, str]:
    if consumer_task is not None and consumer_task.done():
        raise RuntimeError("Background consumer stopped; inspect service logs")
    return {"status": "healthy"}


def create_app(router: APIRouter, background: Callable[[], Coroutine[object, object, None]] | None = None) -> FastAPI:
    global consumer
    consumer = background
    app = FastAPI(lifespan=lifespan)
    app.add_middleware(TraceMiddleware)
    app.add_api_route("/health", health)
    app.include_router(router)
    return app
