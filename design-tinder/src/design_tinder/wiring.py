"""Shared FastAPI lifespan, dependencies, and health check wiring."""

import asyncio
from collections.abc import AsyncGenerator, Callable, Coroutine
from contextlib import asynccontextmanager
from dataclasses import dataclass
from typing import Annotated, Any

import httpx
from fastapi import APIRouter, Depends, FastAPI, Request

from design_tinder.activity_store import ActivityStore
from design_tinder.database import Database
from design_tinder.realtime_broker import RealtimeBroker
from design_tinder.redis_store import RedisStore
from design_tinder.settings import Settings
from design_tinder.tracing import TraceContext, TraceMiddleware, configure_tracing, get_trace_context

type BackgroundStarter = Callable[[ServiceResources], Coroutine[Any, Any, None]]


@dataclass(slots=True)
class ServiceResources:
    settings: Settings
    database: Database
    activity_store: ActivityStore
    redis_store: RedisStore
    realtime_broker: RealtimeBroker
    http_client: httpx.AsyncClient


async def open_resources(service_name: str) -> ServiceResources:
    settings = Settings()
    configure_tracing(service_name, settings.instance_id)
    database = Database(settings.db_path)
    await database.connect()
    redis_store = RedisStore(settings.redis_url)
    return ServiceResources(
        settings,
        database,
        ActivityStore(database),
        redis_store,
        RealtimeBroker(redis_store.client),
        httpx.AsyncClient(timeout=10.0),
    )


def create_service_app(
    service_name: str, router: APIRouter, background_task: BackgroundStarter | None = None
) -> FastAPI:
    """Build a FastAPI service with tracing, health check, and shared resources."""

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncGenerator[None]:
        resources = await open_resources(service_name)
        app.state.resources = resources
        runner = asyncio.create_task(background_task(resources)) if background_task is not None else None
        try:
            yield
        finally:
            if runner is not None:
                runner.cancel()
            await resources.http_client.aclose()
            await resources.redis_store.close()
            await resources.database.close()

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
