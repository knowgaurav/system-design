"""CDN (3.1): streaming flow.
A5 receive_content_request -> A5a read_cached_object -> A7a fetch_origin_object.
A7b cache_content_object -> A7c deliver_content_object.
"""

import asyncio

from fastapi import APIRouter, Response

from design_youtube import wiring
from design_youtube.models import ContentObject
from design_youtube.settings import STORAGE, settings
from design_youtube.tracing import TraceContext, trace_event, traced_request

router = APIRouter()
cached_objects: dict[str, ContentObject] = {}


@router.get("/{key:path}")
async def receive_content_request(
    key: str, response: Response, trace: wiring.Trace, cache: bool = True
) -> ContentObject:
    """Streaming A5: serve immutable content from this edge's independent cache."""
    content = read_cached_object(key, cache, trace)
    hit = content is not None
    if content is None:
        content = await fetch_origin_object(key, trace)
        if cache:
            cache_content_object(key, content, trace)
    return await deliver_content_object(content, response, hit, trace)


def read_cached_object(key: str, enabled: bool, trace: TraceContext) -> ContentObject | None:
    """Streaming A5a: look up the edge cache or explicitly bypass it for experiments."""
    content = None
    if enabled:
        content = cached_objects.get(key)
    trace_event("CACHE_HIT" if content else "CACHE_MISS", trace, key)
    return content


async def fetch_origin_object(key: str, trace: TraceContext) -> ContentObject:
    """Streaming A7a: fetch absent content with injected origin transit latency."""
    await asyncio.sleep(settings.origin_delay)
    response = await traced_request(wiring.http_client, "GET", f"{STORAGE}/objects/{key}", trace)
    response.raise_for_status()
    return ContentObject.model_validate_json(response.content)


def cache_content_object(key: str, content: ContentObject, trace: TraceContext) -> None:
    """Streaming A7b: retain origin content for subsequent requests at this edge."""
    cached_objects[key] = content
    trace_event("WRITE", trace, f"edge cache {key}")


async def deliver_content_object(
    content: ContentObject, response: Response, hit: bool, trace: TraceContext
) -> ContentObject:
    """Streaming A7c: deliver cached or fetched bytes to the player."""
    await asyncio.sleep(0.005)
    response.headers["x-cache"] = "HIT" if hit else "MISS"
    trace_event("DELIVER", trace, f"bytes={len(content.content)}")
    return content


app = wiring.create_app(router)
