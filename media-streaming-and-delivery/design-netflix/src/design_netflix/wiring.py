import asyncio
from collections.abc import AsyncGenerator, Callable, Coroutine
from contextlib import AsyncExitStack, asynccontextmanager
from typing import Annotated

import aiosqlite
import httpx
from fastapi import APIRouter, Depends, FastAPI
from redis.asyncio import Redis

from design_netflix.settings import settings
from design_netflix.store import SCHEMA
from design_netflix.tracing import TraceContext, TraceMiddleware, configure_tracing, get_trace_context

type BackgroundWorker = Callable[[], Coroutine[object, object, None]]
Trace = Annotated[TraceContext, Depends(get_trace_context)]

http_client: httpx.AsyncClient
redis_client: Redis
database: aiosqlite.Connection
worker: BackgroundWorker | None = None
worker_task: asyncio.Task[None] | None = None
edge_cache: dict[str, str] = {}
cached_content_ids: set[str] = set()


@asynccontextmanager
async def lifespan(_app: FastAPI) -> AsyncGenerator[None]:
    global http_client, redis_client, database, worker_task
    configure_tracing(settings.service, settings.instance_id)
    async with AsyncExitStack() as stack:
        http_client = await stack.enter_async_context(httpx.AsyncClient(timeout=15.0))
        redis_client = Redis(host="127.0.0.1", port=settings.redis_port, decode_responses=True, socket_timeout=None)
        stack.push_async_callback(redis_client.aclose)
        if settings.service not in {"api_gateway", "cdn_edge"}:
            db_name = "origin_storage.db" if settings.service == "origin_storage" else "netflix.db"
            database = await stack.enter_async_context(aiosqlite.connect(db_name, timeout=30.0))
            await database.execute("PRAGMA busy_timeout=30000")
            await database.executescript(SCHEMA)
        async with asyncio.TaskGroup() as group:
            if worker is not None:
                worker_task = group.create_task(worker())
            yield
            if worker_task is not None:
                worker_task.cancel()


async def health() -> dict[str, str]:
    if worker_task is not None and worker_task.done():
        raise RuntimeError("Background transcoding worker stopped")
    return {"status": "ok", "service": settings.service, "instance": settings.instance_id}


def create_app(router: APIRouter, background: BackgroundWorker | None = None) -> FastAPI:
    global worker
    worker = background
    app = FastAPI(lifespan=lifespan)
    app.add_middleware(TraceMiddleware)
    app.add_api_route("/health", health)
    app.include_router(router)
    return app
