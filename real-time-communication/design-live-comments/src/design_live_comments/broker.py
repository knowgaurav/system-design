"""Typed boundaries for redis-py 8's partially annotated convenience methods."""

from redis.asyncio import Redis
from redis.asyncio.client import PubSub


# redis-py 8.1 leaves convenience-method **kwargs untyped; constrain the four call sites.
def connect_broker(url: str) -> Redis:
    return Redis.from_url(url, decode_responses=True)  # pyright: ignore[reportUnknownMemberType]


async def ping_broker(broker: Redis) -> None:
    await broker.ping()  # pyright: ignore[reportUnknownMemberType]


def open_subscription(broker: Redis) -> PubSub:
    return broker.pubsub()  # pyright: ignore[reportUnknownMemberType]


async def publish(broker: Redis, channel: str, envelope: str) -> None:
    await broker.publish(channel, envelope)  # pyright: ignore[reportUnknownMemberType]
