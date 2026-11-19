"""Redis adapter for match detection, online connection registry, gateway Pub/Sub, and offline push queue."""

import asyncio
from collections.abc import AsyncIterator
from typing import Any

from redis.asyncio import Redis

from design_tinder.models import RealtimeEvent
from design_tinder.tracing import TraceContext, TraceEnvelope

ONLINE_USERS_KEY = "online_users"
ATOMIC_MATCH_LUA = (
    "if redis.call('SISMEMBER', KEYS[1], ARGV[2]) == 1 then "
    "redis.call('SREM', KEYS[1], ARGV[2]) return 1 end "
    "redis.call('SADD', KEYS[2], ARGV[1]) return 0"
)


async def iter_pubsub_envelopes(pubsub: Any) -> AsyncIterator[TraceEnvelope[RealtimeEvent]]:
    """Yield decoded TraceEnvelope payloads from an active Redis Pub/Sub stream."""
    async for message in pubsub.listen():
        if message["type"] == "message":
            yield TraceEnvelope[RealtimeEvent].model_validate_json(str(message["data"]))


class RealtimeBroker:
    def __init__(self, client: Redis) -> None:
        self.raw: Any = client

    async def mark_swiped(self, user_id: str, target_user_id: str) -> None:
        await self.raw.sadd(f"already_swiped:{user_id}", target_user_id)

    async def check_or_store_like_atomic(self, user_id: str, target_user_id: str) -> bool:
        """Atomically check for a mutual like or store a pending like via Lua (Section 4.3 & 6.2)."""
        matched = await self.raw.eval(
            ATOMIC_MATCH_LUA, 2, f"liked_by:{user_id}", f"liked_by:{target_user_id}", user_id, target_user_id
        )
        return int(matched) == 1

    async def check_or_store_like_naive(self, user_id: str, target_user_id: str) -> bool:
        """Non-atomic SISMEMBER then SADD used by match_race to expose concurrent race conditions."""
        already_liked = int(await self.raw.sismember(f"liked_by:{user_id}", target_user_id)) == 1
        await asyncio.sleep(0.005)
        if already_liked:
            await self.raw.srem(f"liked_by:{user_id}", target_user_id)
            return True
        await self.raw.sadd(f"liked_by:{target_user_id}", user_id)
        return False

    async def register_online_user(self, user_id: str, gateway_instance: str) -> None:
        await self.raw.hset(ONLINE_USERS_KEY, user_id, gateway_instance)

    async def unregister_online_user(self, user_id: str) -> None:
        await self.raw.hdel(ONLINE_USERS_KEY, user_id)

    async def lookup_user_gateway(self, user_id: str) -> str | None:
        gateway_id = await self.raw.hget(ONLINE_USERS_KEY, user_id)
        return str(gateway_id) if gateway_id is not None else None

    async def publish_to_gateway(self, gateway_instance: str, event: RealtimeEvent, trace_context: TraceContext) -> str:
        channel = f"ws:gateway:{gateway_instance}"
        envelope = TraceEnvelope[RealtimeEvent].wrap(event, trace_context)
        await self.raw.publish(channel, envelope.model_dump_json())
        return channel

    async def enqueue_push_notification(self, event: RealtimeEvent, trace_context: TraceContext) -> str:
        queue_key = f"push_queue:{event.target_user_id}"
        envelope = TraceEnvelope[RealtimeEvent].wrap(event, trace_context)
        await self.raw.rpush(queue_key, envelope.model_dump_json())
        return queue_key

    async def consume_gateway_messages(self, gateway_instance: str) -> AsyncIterator[TraceEnvelope[RealtimeEvent]]:
        channel = f"ws:gateway:{gateway_instance}"
        pubsub = self.raw.pubsub()
        await pubsub.subscribe(channel)
        try:
            async for envelope in iter_pubsub_envelopes(pubsub):
                yield envelope
        finally:
            await pubsub.unsubscribe(channel)
            await pubsub.aclose()
