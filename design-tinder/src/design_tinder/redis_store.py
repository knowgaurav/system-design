"""Thin async Redis adapter for GEO indexing, caching, matching, presence, and routing."""

from typing import Any, cast

from redis.asyncio import Redis

GEO_KEY = "user_locations"


class RedisStore:
    def __init__(self, redis_url: str) -> None:
        redis_factory = cast(Any, Redis)
        self.client: Redis = redis_factory.from_url(redis_url, decode_responses=True)

    async def close(self) -> None:
        """Close the Redis connection pool."""
        await self.client.aclose()

    async def set_user_location(self, user_id: str, longitude: float, latitude: float) -> None:
        """Index or update a user's coordinates in Redis GEO."""
        raw_client = cast(Any, self.client)
        await raw_client.geoadd(GEO_KEY, (longitude, latitude, user_id))

    async def invalidate_profile_cache(self, user_id: str) -> int:
        """Delete a user's cached profile entry so future reads hydrate fresh data."""
        raw_client = cast(Any, self.client)
        deleted = await raw_client.delete(f"profile:{user_id}")
        return int(deleted)
