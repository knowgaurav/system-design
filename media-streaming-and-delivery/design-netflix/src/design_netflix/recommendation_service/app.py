"""Recommendation Service (4.2, 6.3): generate_recommendations, filter_mature_content, build_personalized_rows."""

from fastapi import APIRouter, HTTPException, status

from design_netflix import store, wiring
from design_netflix.models import ContentMetadata, RecommendationResponse, RecommendationRow, ViewingHistoryEntry
from design_netflix.tracing import TraceEvent, trace_event

MATURE_RATINGS = frozenset({"TV-MA", "R"})
router = APIRouter()


@router.get("/recommendations/{profile_id}")
async def generate_recommendations(profile_id: str, trace: wiring.Trace) -> RecommendationResponse:
    """Flow 2, step 2.4: build personalized rows from viewing history and content attributes."""
    profile = await store.read_profile(wiring.database, profile_id)
    if profile is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Unknown profile {profile_id}")
    history = await store.list_viewing_history(wiring.database, profile_id)
    trace_event(TraceEvent.READ, trace, f"viewing_history:{profile_id} ({len(history)} entries)")
    eligible = filter_mature_content(await store.list_ready_content(wiring.database), profile.is_kids_profile)
    rows = build_personalized_rows(history, eligible)
    trace_event(TraceEvent.STATE, trace, f"recommended {len(rows)} rows for {profile_id}")
    return RecommendationResponse(profile_id=profile_id, rows=rows)


def filter_mature_content(items: list[ContentMetadata], is_kids_profile: bool) -> list[ContentMetadata]:
    """Flow 2, step 2.4: exclude mature titles when profile is marked as a kids profile."""
    if not is_kids_profile:
        return items
    return [item for item in items if item.maturity_rating not in MATURE_RATINGS]


def popularity_sort_key(item: ContentMetadata) -> tuple[int, str]:
    """Flow 2, step 2.4 helper: order titles by popularity descending, then content_id."""
    return (-item.popularity, item.content_id)


def build_personalized_rows(
    history: list[ViewingHistoryEntry], eligible: list[ContentMetadata]
) -> list[RecommendationRow]:
    """Flow 2, step 2.4: build Continue Watching, Because You Watched X, and Trending Now rows."""
    by_id = {item.content_id: item for item in eligible}
    rows: list[RecommendationRow] = []
    in_progress = [entry for entry in history if not entry.completed and entry.content_id in by_id]
    if in_progress:
        progress = {entry.content_id: entry.progress_seconds for entry in in_progress}
        rows.append(
            RecommendationRow(
                title="Continue Watching",
                row_type="continue_watching",
                content_ids=list(progress),
                progress_by_content=progress,
            )
        )
    similar = build_similar_genre_row(history, by_id, eligible)
    if similar is not None:
        rows.append(similar)
    trending = [item.content_id for item in sorted(eligible, key=popularity_sort_key)]
    rows.append(RecommendationRow(title="Trending Now", row_type="trending", content_ids=trending))
    return rows


def build_similar_genre_row(
    history: list[ViewingHistoryEntry], by_id: dict[str, ContentMetadata], eligible: list[ContentMetadata]
) -> RecommendationRow | None:
    """Flow 2, step 2.4 helper: content-based filtering matching the latest watched title's genre."""
    watched_ids = {entry.content_id for entry in history}
    seed = next((by_id[entry.content_id] for entry in history if entry.content_id in by_id), None)
    if seed is None:
        return None
    matches = [item.content_id for item in eligible if item.genre == seed.genre and item.content_id not in watched_ids]
    if not matches:
        return None
    return RecommendationRow(title=f"Because You Watched {seed.title}", row_type="similar", content_ids=matches)


app = wiring.create_app(router)
