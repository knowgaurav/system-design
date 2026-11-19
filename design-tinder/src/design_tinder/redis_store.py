"""Thin async Redis adapter for GEO indexing, caching, matching, presence, and routing."""

from typing import Any, cast

from redis.asyncio import Redis

from design_tinder.models import ProfileRecord

GEO_KEY = "user_locations"


class RedisStore:
    def __init__(self, redis_url: str) -> None:
        redis_factory = cast(Any, Redis)
        self.client: Redis = redis_factory.from_url(redis_url, decode_responses=True)

    async def close(self) -> None:
        await self.client.aclose()

    async def set_user_location(self, user_id: str, longitude: float, latitude: float) -> None:
        """Index or update a user's coordinates in Redis GEO."""
        raw_client = cast(Any, self.client)
        await raw_client.geoadd(GEO_KEY, (longitude, latitude, user_id))

    async def find_nearby_users(self, longitude: float, latitude: float, radius_km: int) -> list[tuple[str, float]]:
        """Query Redis GEO for users within radius_km sorted by ascending distance."""
        raw_client = cast(Any, self.client)
        results = await raw_client.geosearch(
            GEO_KEY, longitude=longitude, latitude=latitude, radius=radius_km, unit="km", withdist=True, sort="ASC"
        )
        return [(str(member), round(float(distance), 2)) for member, distance in results]

    async def invalidate_profile_cache(self, user_id: str) -> int:
        """Delete a user's cached profile entry so future reads hydrate fresh data."""
        raw_client = cast(Any, self.client)
        return int(await raw_client.delete(f"profile:{user_id}"))

    async def get_json(self, key: str) -> str | None:
        raw_client = cast(Any, self.client)
        value = await raw_client.get(key)
        return str(value) if value is not None else None

    async def set_json(self, key: str, payload_json: str, ttl_sec: int) -> None:
        raw_client = cast(Any, self.client)
        await raw_client.set(key, payload_json, ex=ttl_sec)

    async def get_cached_profiles(self, user_ids: list[str]) -> dict[str, ProfileRecord]:
        """Batch-read cached profiles from Redis via MGET."""
        if not user_ids:
            return {}
        raw_client = cast(Any, self.client)
        raw_values = await raw_client.mget([f"profile:{user_id}" for user_id in user_ids])
        found: dict[str, ProfileRecord] = {}
        for user_id, raw_value in zip(user_ids, raw_values, strict=True):
            if raw_value is not None:
                found[user_id] = ProfileRecord.model_validate_json(str(raw_value))
        return found

    async def cache_profiles(self, profiles: list[ProfileRecord], ttl_sec: int) -> None:
        """Populate Redis profile cache entries with TTL."""
        if not profiles:
            return
        raw_client = cast(Any, self.client)
        async with raw_client.pipeline(transaction=False) as pipeline:
            for profile in profiles:
                pipeline.set(f"profile:{profile.user_id}", profile.model_dump_json(), ex=ttl_sec)
            await pipeline.execute()

    async def get_swiped_ids(self, user_id: str) -> set[str]:
        """Return the set of target user IDs already swiped by user_id."""
        raw_client = cast(Any, self.client)
        members = await raw_client.smembers(f"already_swiped:{user_id}")
        return {str(member) for member in members}
