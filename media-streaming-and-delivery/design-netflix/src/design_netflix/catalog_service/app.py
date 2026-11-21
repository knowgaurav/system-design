"""Catalog Service (3.1, 4.2): parallel metadata cache-aside + recommendations -> row assembly."""

import asyncio

from fastapi import APIRouter

from design_netflix import redis_store, store, wiring
from design_netflix.models import (
    CatalogItem,
    CatalogResponse,
    CatalogRow,
    ContentMetadata,
    RecommendationResponse,
    RecommendationRow,
)
from design_netflix.settings import RECOMMENDATION_URL
from design_netflix.tracing import TraceContext, TraceEvent, trace_event, traced_request

router = APIRouter()


@router.get("/catalog")
async def get_content_catalog(
    user_id: str, profile_id: str, trace: wiring.Trace, cache: bool = True
) -> CatalogResponse:
    """Flow 2, step 2.2: fetch metadata and recommendations in parallel and assemble home rows."""
    catalog_by_id, recommendations = await fetch_catalog_inputs_in_parallel(profile_id, cache, trace)
    rows = assemble_catalog_rows(recommendations.rows, catalog_by_id, trace)
    return CatalogResponse(user_id=user_id, profile_id=profile_id, rows=rows)


async def fetch_catalog_inputs_in_parallel(
    profile_id: str, use_cache: bool, trace: TraceContext
) -> tuple[dict[str, ContentMetadata], RecommendationResponse]:
    """Flow 2, step 2.2: run hot metadata lookup and recommendation call concurrently."""
    async with asyncio.TaskGroup() as group:
        metadata_task = group.create_task(load_ready_content_metadata(use_cache, trace))
        recs_task = group.create_task(fetch_personalized_recommendations(profile_id, trace))
    return metadata_task.result(), recs_task.result()


async def load_ready_content_metadata(use_cache: bool, trace: TraceContext) -> dict[str, ContentMetadata]:
    """Flow 2, step 2.3: read ready content metadata from Redis cache or fall back to Content DB."""
    if use_cache:
        cached = await redis_store.get_cached_catalog(wiring.redis_client)
        if cached is not None:
            trace_event(TraceEvent.CACHE_HIT, trace, f"content:meta ({len(cached)} titles)")
            return cached
        trace_event(TraceEvent.CACHE_MISS, trace, "content:meta")
    items = await store.list_ready_content(wiring.database)
    trace_event(TraceEvent.READ, trace, f"content ({len(items)} ready titles)")
    if use_cache:
        await redis_store.cache_catalog(wiring.redis_client, items)
        trace_event(TraceEvent.WRITE, trace, f"redis:content:meta ({len(items)} cached)")
    return {item.content_id: item for item in items}


async def fetch_personalized_recommendations(profile_id: str, trace: TraceContext) -> RecommendationResponse:
    """Flow 2, step 2.4: request personalized rows from Recommendation Service."""
    response = await traced_request(
        wiring.http_client, "GET", f"{RECOMMENDATION_URL}/recommendations/{profile_id}", trace
    )
    response.raise_for_status()
    return RecommendationResponse.model_validate(response.json())


def assemble_catalog_rows(
    rec_rows: list[RecommendationRow], catalog_by_id: dict[str, ContentMetadata], trace: TraceContext
) -> list[CatalogRow]:
    """Flow 2, step 2.5: hydrate recommendation rows with titles, genres, and watch progress."""
    assembled: list[CatalogRow] = []
    for rec_row in rec_rows:
        items = build_row_items(rec_row, catalog_by_id)
        if items:
            assembled.append(CatalogRow(title=rec_row.title, row_type=rec_row.row_type, items=items))
    trace_event(TraceEvent.STATE, trace, f"assembled {len(assembled)} catalog rows")
    return assembled


def build_row_items(rec_row: RecommendationRow, catalog_by_id: dict[str, ContentMetadata]) -> list[CatalogItem]:
    """Flow 2, step 2.5 helper: map recommendation content IDs into hydrated catalog items."""
    items: list[CatalogItem] = []
    for content_id in rec_row.content_ids:
        content = catalog_by_id.get(content_id)
        if content is None:
            continue
        progress = rec_row.progress_by_content.get(content_id)
        percent = int((progress / content.duration_seconds) * 100) if progress and content.duration_seconds else None
        items.append(
            CatalogItem(
                **content.model_dump(include={"content_id", "title", "genre", "maturity_rating", "duration_seconds"}),
                progress_percent=percent,
            )
        )
    return items


app = wiring.create_app(router)
