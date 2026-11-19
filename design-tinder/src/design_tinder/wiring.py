"""Shared FastAPI lifespan, dependencies, and health check wiring."""

import asyncio
from collections.abc import AsyncGenerator, Callable, Coroutine
from contextlib import asynccontextmanager
from dataclasses import dataclass
from typing import Annotated, Any

import httpx
from fastapi import APIRouter, Depends, FastAPI, Request

from design_tinder.database import Database
from design_tinder.redis_store import RedisStore
from design_tinder.settings import Settings
from design_tinder.tracing import TraceContext, TraceMiddleware, configure_tracing, get_trace_context

type BackgroundStarter = Callable[[ServiceResources], Coroutine[Any, Any, None]]


@dataclass(slots=True)
class ServiceResources:
    settings: Settings
    database: Database
    redis_store: RedisStore
    http_client: httpx.AsyncClient


@asynccontextmanager
async def service_lifespan(
    app: FastAPI, service_name: str, background_task: BackgroundStarter | None
) -> AsyncGenerator[None]:
    """Open shared DB, Redis, HTTP client, and optional background consumer."""
    settings = Settings()
    configure_tracing(service_name, settings.instance_id)
    database = Database(settings.db_path)
    await database.connect()
    resources = ServiceResources(settings, database, RedisStore(settings.redis_url), httpx.AsyncClient(timeout=10.0))
    app.state.resources = resources
    runner = asyncio.create_task(background_task(resources)) if background_task is not None else None
    try:
        yield
    finally:
        if runner is not None:
            runner.cancel()
        await resources.http_client.aclose()
        await resources.redis_store.close()
        await database.close()


def create_service_app(
    service_name: str, router: APIRouter, background_task: BackgroundStarter | None = None
) -> FastAPI:
    """Build a FastAPI service with tracing, health check, and shared resources."""

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncGenerator[None]:
        async with service_lifespan(app, service_name, background_task):
            yield

    app = FastAPI(title=service_name, lifespan=lifespan)
    app.add_middleware(TraceMiddleware)
    app.include_router(router)

    @app.get("/health")
    async def health() -> dict[str, str]:
        return {"status": "ok", "service": service_name}

    return app


def get_resources(request: Request) -> ServiceResources:
    return request.app.state.resources


ResourcesDependency = Annotated[ServiceResources, Depends(get_resources)]
TraceDependency = Annotated[TraceContext, Depends(get_trace_context)]
