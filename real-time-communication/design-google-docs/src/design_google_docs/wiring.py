"""Plumbing: lifespan, infrastructure clients, and FastAPI dependencies for every service."""

import asyncio
from collections.abc import AsyncGenerator, Callable, Coroutine
from contextlib import AbstractAsyncContextManager, asynccontextmanager
from dataclasses import dataclass
from typing import Annotated, cast

import httpx
from fastapi import Depends, FastAPI, Header, Request, WebSocket
from redis.asyncio import Redis, from_url

from design_google_docs.caching_layer import CachingLayer
from design_google_docs.document_store import DocumentStore, create_schema
from design_google_docs.message_queue import MessageQueue
from design_google_docs.settings import Settings
from design_google_docs.tracing import TraceContext, configure_tracing, get_trace_context

settings = Settings()


@dataclass(slots=True, frozen=True)
class Resources:
    document_store: DocumentStore
    caching_layer: CachingLayer
    message_queue: MessageQueue
    http_client: httpx.AsyncClient
    redis_client: Redis


type BackgroundLoop = Callable[[Resources], Coroutine[None, None, None]]


async def open_resources() -> Resources:
    await create_schema(settings.database_path)
    redis_client = from_url(settings.redis_url, decode_responses=True)
    return Resources(
        document_store=await DocumentStore.open(settings.database_path),
        caching_layer=CachingLayer(redis_client),
        message_queue=MessageQueue(redis_client),
        http_client=httpx.AsyncClient(base_url=settings.document_service_url, timeout=10),
        redis_client=redis_client,
    )


async def close_resources(resources: Resources) -> None:
    await resources.http_client.aclose()
    await resources.redis_client.aclose()
    await resources.document_store.close()


def build_lifespan(
    service_name: str, background_loop: BackgroundLoop | None = None
) -> Callable[[FastAPI], AbstractAsyncContextManager[None]]:
    @asynccontextmanager
    async def lifespan(application: FastAPI) -> AsyncGenerator[None]:
        configure_tracing(service_name, settings.instance_id)
        resources = await open_resources()
        application.state.resources = resources
        loop_task = None
        if background_loop is not None:
            loop_task = asyncio.create_task(background_loop(resources))
        yield
        if loop_task is not None:
            loop_task.cancel()
        await close_resources(resources)

    return lifespan


def get_resources(request: Request) -> Resources:
    return cast(Resources, request.app.state.resources)


def get_websocket_resources(websocket: WebSocket) -> Resources:
    return cast(Resources, websocket.app.state.resources)


ResourcesDependency = Annotated[Resources, Depends(get_resources)]
WebSocketResourcesDependency = Annotated[Resources, Depends(get_websocket_resources)]
TraceDependency = Annotated[TraceContext, Depends(get_trace_context)]
UserIdHeader = Annotated[str, Header(alias="x-user-id")]
