"""Recommendation Service: Flow 2 — Location-Based Discovery (chapter sections 3.2, 4.2, 6.1).

Flow 2 steps:
1. get_recommendations         accept coordinates and run the discovery pipeline
2. check_recommendation_cache  return cached recommendations if present for this location bucket
3. find_nearby_users           update requester coordinates and query Redis GEO within max_distance_km
4. fetch_candidate_profiles    exclude already_swiped, hydrate profiles via Redis cache + DB fallback
5. filter_and_rank_candidates  enforce mutual age/gender preferences and rank by completeness + recency
6. cache_recommendations       store the ranked batch in Redis with TTL
"""

from fastapi import APIRouter, HTTPException, status

from design_tinder.models import ProfileCard, ProfileRecord, RecommendationsResponse
from design_tinder.recommendation_service.ranking import compute_age, matches_mutually, score_candidate_profile
from design_tinder.tracing import TraceContext, TraceEvent, trace_event
from design_tinder.wiring import ResourcesDependency, ServiceResources, TraceDependency, create_service_app

router = APIRouter()


@router.get("/recommendations")
async def get_recommendations(
    user_id: str,
    latitude: float,
    longitude: float,
    resources: ResourcesDependency,
    trace_context: TraceDependency,
    limit: int = 20,
    cache_mode: str = "full",
) -> RecommendationsResponse:
    """Flow 2, step 1: accept coordinates and run the discovery pipeline."""
    cache_key = f"recs:{user_id}:{round(latitude, 2)}:{round(longitude, 2)}"
    if cache_mode == "full":
        cached = await check_recommendation_cache(cache_key, resources, trace_context)
        if cached is not None:
            return cached
    requester = await resources.database.get_profile(user_id)
    if requester is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="requester profile not found")
    nearby = await find_nearby_users(requester, latitude, longitude, resources, trace_context)
    profiles = await fetch_candidate_profiles(user_id, nearby, cache_mode, resources, trace_context)
    cards = filter_and_rank_candidates(requester, nearby, profiles, limit, trace_context)
    response = RecommendationsResponse(profiles=cards, remaining_count=len(profiles))
    if cache_mode == "full":
        await cache_recommendations(cache_key, response, resources, trace_context)
    return response


async def check_recommendation_cache(
    cache_key: str, resources: ServiceResources, trace_context: TraceContext
) -> RecommendationsResponse | None:
    """Flow 2, step 2: return cached recommendations if present for this location bucket."""
    raw = await resources.redis_store.get_json(cache_key)
    if raw is None:
        trace_event(TraceEvent.CACHE_MISS, trace_context, cache_key)
        return None
    trace_event(TraceEvent.CACHE_HIT, trace_context, cache_key)
    return RecommendationsResponse.model_validate_json(raw).model_copy(update={"cache_hit": True})


async def find_nearby_users(
    requester: ProfileRecord,
    latitude: float,
    longitude: float,
    resources: ServiceResources,
    trace_context: TraceContext,
) -> list[tuple[str, float]]:
    """Flow 2, step 3: update requester coordinates and query Redis GEO within max_distance_km."""
    radius_km = requester.preferences.max_distance_km
    await resources.redis_store.set_user_location(requester.user_id, longitude, latitude)
    nearby = await resources.redis_store.find_nearby_users(longitude, latitude, radius_km)
    candidates = [(member, dist) for member, dist in nearby if member != requester.user_id]
    trace_event(TraceEvent.READ, trace_context, f"GEOSEARCH user_locations ({radius_km}km -> {len(candidates)} users)")
    return candidates


async def fetch_candidate_profiles(
    user_id: str,
    nearby: list[tuple[str, float]],
    cache_mode: str,
    resources: ServiceResources,
    trace_context: TraceContext,
) -> dict[str, ProfileRecord]:
    """Flow 2, step 4: exclude already_swiped, hydrate profiles via Redis cache + DB fallback."""
    swiped_ids = await resources.redis_store.get_swiped_ids(user_id)
    trace_event(TraceEvent.READ, trace_context, f"SMEMBERS already_swiped:{user_id} ({len(swiped_ids)} swiped)")
    candidate_ids = [candidate_id for candidate_id, _ in nearby if candidate_id not in swiped_ids]
    use_cache = cache_mode in ("full", "profile")
    cached = await resources.redis_store.get_cached_profiles(candidate_ids) if use_cache else {}
    missing_ids = [candidate_id for candidate_id in candidate_ids if candidate_id not in cached]
    if use_cache and cached:
        trace_event(TraceEvent.CACHE_HIT, trace_context, f"profile cache ({len(cached)}/{len(candidate_ids)})")
    if not missing_ids:
        return cached
    trace_event(TraceEvent.CACHE_MISS, trace_context, f"profile cache ({len(missing_ids)} misses)")
    fetched = await resources.database.get_profiles_by_ids(missing_ids)
    trace_event(TraceEvent.READ, trace_context, f"users batch ({len(fetched)} profiles)")
    if use_cache and fetched:
        await resources.redis_store.cache_profiles(list(fetched.values()), resources.settings.profile_cache_ttl_sec)
        trace_event(TraceEvent.WRITE, trace_context, f"populate profile cache ({len(fetched)} profiles)")
    return cached | fetched


def filter_and_rank_candidates(
    requester: ProfileRecord,
    nearby: list[tuple[str, float]],
    profiles: dict[str, ProfileRecord],
    limit: int,
    trace_context: TraceContext,
) -> list[ProfileCard]:
    """Flow 2, step 5: enforce mutual age/gender preferences and rank by completeness + recency."""
    distance_by_id = dict(nearby)
    matched = sorted(
        [profile for profile in profiles.values() if matches_mutually(requester, profile)],
        key=score_candidate_profile,
        reverse=True,
    )
    cards: list[ProfileCard] = []
    for profile in matched[:limit]:
        cards.append(
            ProfileCard(
                user_id=profile.user_id,
                name=profile.name,
                age=compute_age(profile.birth_date),
                bio=profile.bio,
                photos=profile.photos,
                distance_km=distance_by_id[profile.user_id],
            )
        )
    trace_event(TraceEvent.STATE, trace_context, f"filter+rank ({len(profiles)} -> {len(cards)} cards)")
    return cards


async def cache_recommendations(
    cache_key: str, response: RecommendationsResponse, resources: ServiceResources, trace_context: TraceContext
) -> None:
    """Flow 2, step 6: store the ranked batch in Redis with TTL."""
    await resources.redis_store.set_json(cache_key, response.model_dump_json(), resources.settings.rec_cache_ttl_sec)
    trace_event(TraceEvent.WRITE, trace_context, f"{cache_key} ({len(response.profiles)} cards)")


app = create_service_app("recommendation_service", router)
