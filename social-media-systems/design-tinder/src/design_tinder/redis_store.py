"""Thin async Redis adapter for GEO indexing and discovery caching."""

from typing import Any, cast

from redis.asyncio import Redis

from design_tinder.models import ProfileRecord

GEO_KEY = "user_locations"


class RedisStore:
    def __init__(self, redis_url: str) -> None:
        self.client: Redis = cast(Any, Redis).from_url(redis_url, decode_responses=True)
        self.raw: Any = self.client

    async def close(self) -> None:
        await self.client.aclose()

    async def set_user_location(self, user_id: str, longitude: float, latitude: float) -> None:
        await self.raw.geoadd(GEO_KEY, (longitude, latitude, user_id))

    async def find_nearby_users(self, longitude: float, latitude: float, radius_km: int) -> list[tuple[str, float]]:
        results = await self.raw.geosearch(
            GEO_KEY, longitude=longitude, latitude=latitude, radius=radius_km, unit="km", withdist=True, sort="ASC"
        )
        return [(str(member), round(float(distance), 2)) for member, distance in results]

    async def invalidate_profile_cache(self, user_id: str) -> int:
        return int(await self.raw.delete(f"profile:{user_id}"))

    async def get_json(self, key: str) -> str | None:
        value = await self.raw.get(key)
        return str(value) if value is not None else None

    async def set_json(self, key: str, payload_json: str, ttl_sec: int) -> None:
        await self.raw.set(key, payload_json, ex=ttl_sec)

    async def get_cached_profiles(self, user_ids: list[str]) -> dict[str, ProfileRecord]:
        if not user_ids:
            return {}
        raw_values = await self.raw.mget([f"profile:{user_id}" for user_id in user_ids])
        found: dict[str, ProfileRecord] = {}
        for user_id, raw_value in zip(user_ids, raw_values, strict=True):
            if raw_value is not None:
                found[user_id] = ProfileRecord.model_validate_json(str(raw_value))
        return found

    async def cache_profiles(self, profiles: list[ProfileRecord], ttl_sec: int) -> None:
        if not profiles:
            return
        async with self.raw.pipeline(transaction=False) as pipeline:
            for profile in profiles:
                pipeline.set(f"profile:{profile.user_id}", profile.model_dump_json(), ex=ttl_sec)
            await pipeline.execute()

    async def get_swiped_ids(self, user_id: str) -> set[str]:
        return {str(member) for member in await self.raw.smembers(f"already_swiped:{user_id}")}
