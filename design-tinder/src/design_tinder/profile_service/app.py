"""Profile Service: Flow 1 — Profile Management (chapter sections 3.1, 4.1, 6.4).

Flow 1 steps:
1. upsert_user_profile          accept profile, preferences, and coordinates
2. save_profile_and_preferences write users and preferences rows to the database
3. index_user_location          update the user's coordinates in Redis GEO
4. invalidate_profile_cache     evict profile:{user_id} from Redis so reads stay fresh
"""

from fastapi import APIRouter, HTTPException, status

from design_tinder.database import Database
from design_tinder.models import ProfileRecord, ProfileResponse, ProfileUpsert
from design_tinder.redis_store import RedisStore
from design_tinder.tracing import TraceContext, TraceEvent, trace_event
from design_tinder.wiring import DatabaseDependency, RedisDependency, TraceDependency, create_service_app

router = APIRouter()


@router.put("/users/{user_id}/profile")
async def upsert_user_profile(
    user_id: str,
    profile_input: ProfileUpsert,
    database: DatabaseDependency,
    redis_store: RedisDependency,
    trace_context: TraceDependency,
) -> ProfileResponse:
    """Flow 1, step 1: accept profile, preferences, and coordinates."""
    profile = await save_profile_and_preferences(user_id, profile_input, database, trace_context)
    await index_user_location(user_id, profile_input, redis_store, trace_context)
    await invalidate_profile_cache(user_id, redis_store, trace_context)
    return ProfileResponse(user_id=user_id, profile=profile, updated_at=profile.last_active)


@router.get("/users/{user_id}/profile")
async def read_user_profile(
    user_id: str, database: DatabaseDependency, trace_context: TraceDependency
) -> ProfileRecord:
    """Read a stored user profile from the Profile DB."""
    profile = await database.get_profile(user_id)
    trace_event(TraceEvent.READ, trace_context, f"users (user_id={user_id})")
    if profile is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="profile not found")
    return profile


async def save_profile_and_preferences(
    user_id: str, profile_input: ProfileUpsert, database: Database, trace_context: TraceContext
) -> ProfileRecord:
    """Flow 1, step 2: upsert users and preferences rows in the database."""
    profile = await database.upsert_profile_and_preferences(user_id, profile_input)
    trace_event(TraceEvent.WRITE, trace_context, f"users+preferences (user_id={user_id})")
    return profile


async def index_user_location(
    user_id: str, profile_input: ProfileUpsert, redis_store: RedisStore, trace_context: TraceContext
) -> None:
    """Flow 1, step 3: update the user's coordinates in Redis GEO."""
    await redis_store.set_user_location(user_id, profile_input.longitude, profile_input.latitude)
    trace_event(TraceEvent.WRITE, trace_context, f"GEOADD user_locations ({user_id})")


async def invalidate_profile_cache(user_id: str, redis_store: RedisStore, trace_context: TraceContext) -> None:
    """Flow 1, step 4: evict cached profile metadata from Redis."""
    deleted_count = await redis_store.invalidate_profile_cache(user_id)
    trace_event(TraceEvent.STATE, trace_context, f"invalidate profile:{user_id} (evicted={deleted_count})")


app = create_service_app("profile_service", router)
