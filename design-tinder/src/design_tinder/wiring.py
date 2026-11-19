"""Shared FastAPI lifespan, dependencies, and health check wiring."""

from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager
from dataclasses import dataclass
from typing import Annotated

import httpx
from fastapi import APIRouter, Depends, FastAPI, Request

from design_tinder.database import Database
from design_tinder.redis_store import RedisStore
from design_tinder.settings import Settings
from design_tinder.tracing import TraceContext, TraceMiddleware, configure_tracing, get_trace_context


@dataclass(slots=True)
class ServiceResources:
    settings: Settings
    database: Database
    redis_store: RedisStore
    http_client: httpx.AsyncClient


def create_service_app(service_name: str, router: APIRouter) -> FastAPI:
    """Build a FastAPI service with tracing, health check, and shared resources."""

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncGenerator[None]:
        settings = Settings()
        configure_tracing(service_name, settings.instance_id)
        database = Database(settings.db_path)
        await database.connect()
        redis_store = RedisStore(settings.redis_url)
        http_client = httpx.AsyncClient(timeout=10.0)
        app.state.resources = ServiceResources(settings, database, redis_store, http_client)
        try:
            yield
        finally:
            await http_client.aclose()
            await redis_store.close()
            await database.close()

    app = FastAPI(title=service_name, lifespan=lifespan)
    app.add_middleware(TraceMiddleware)
    app.include_router(router)

    @app.get("/health")
    async def health() -> dict[str, str]:
        return {"status": "ok", "service": service_name}

    return app


def get_database(request: Request) -> Database:
    return request.app.state.resources.database


def get_redis_store(request: Request) -> RedisStore:
    return request.app.state.resources.redis_store


def get_http_client(request: Request) -> httpx.AsyncClient:
    return request.app.state.resources.http_client


def get_settings(request: Request) -> Settings:
    return request.app.state.resources.settings


DatabaseDependency = Annotated[Database, Depends(get_database)]
RedisDependency = Annotated[RedisStore, Depends(get_redis_store)]
HttpClientDependency = Annotated[httpx.AsyncClient, Depends(get_http_client)]
SettingsDependency = Annotated[Settings, Depends(get_settings)]
TraceDependency = Annotated[TraceContext, Depends(get_trace_context)]
