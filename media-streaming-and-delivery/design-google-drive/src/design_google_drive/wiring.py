"""Lifespans, shared clients, dependencies, and health plumbing."""

from collections.abc import AsyncGenerator
from contextlib import AsyncExitStack, asynccontextmanager
from typing import Annotated, cast

import aiosqlite
import asyncpg
import httpx
from fastapi import Depends, FastAPI, Request

from design_google_drive.models import HealthStatus
from design_google_drive.settings import settings
from design_google_drive.tracing import (
    TraceContext,
    TraceMiddleware,
    configure_tracing,
    get_trace_context,
)

type DatabasePool = asyncpg.Pool[asyncpg.Record]
type DatabaseConnection = asyncpg.pool.PoolConnectionProxy[asyncpg.Record]


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncGenerator[None]:
    async with AsyncExitStack() as resources:
        app.state.http_client = await resources.enter_async_context(httpx.AsyncClient())
        if app.title == "cloud_storage":
            connection = await resources.enter_async_context(
                aiosqlite.connect(settings.object_database)
            )
            await connection.execute(
                "CREATE TABLE IF NOT EXISTS objects (block_hash TEXT PRIMARY KEY, content BLOB)"
            )
            await connection.commit()
            app.state.object_store = connection
        else:
            app.state.database = await resources.enter_async_context(
                asyncpg.create_pool(settings.database_url, min_size=1, max_size=5)
            )
        yield


def get_database(request: Request) -> DatabasePool:
    return cast(DatabasePool, request.app.state.database)


def get_object_store(request: Request) -> aiosqlite.Connection:
    return cast(aiosqlite.Connection, request.app.state.object_store)


def get_http_client(request: Request) -> httpx.AsyncClient:
    return cast(httpx.AsyncClient, request.app.state.http_client)


async def read_service_health(request: Request) -> HealthStatus:
    if request.app.title == "cloud_storage":
        await get_object_store(request).execute("SELECT 1")
    else:
        await get_database(request).fetchval("SELECT 1")
    return HealthStatus()


def create_app(service_name: str) -> FastAPI:
    configure_tracing(service_name, settings.instance_id)
    application = FastAPI(title=service_name, lifespan=lifespan)
    application.add_middleware(TraceMiddleware)
    application.get("/health")(read_service_health)
    return application


type DatabaseDependency = Annotated[DatabasePool, Depends(get_database)]
type ObjectStoreDependency = Annotated[aiosqlite.Connection, Depends(get_object_store)]
type HttpClientDependency = Annotated[httpx.AsyncClient, Depends(get_http_client)]
type TraceDependency = Annotated[TraceContext, Depends(get_trace_context)]
