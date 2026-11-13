"""Regional topics: first/last viewer subscriptions and bounded local fanout."""

# pyright: strict

import asyncio
from contextlib import suppress
from dataclasses import dataclass
from typing import cast

from anyio import CancelScope
from pydantic import BaseModel
from redis.asyncio import Redis
from redis.asyncio.client import PubSub
from redis.exceptions import RedisError

from design_live_comments.models import Comment, ControlEvent, Cursor, GatewayStats
from design_live_comments.settings import Settings
from design_live_comments.tracing import (
    TraceContext,
    TraceEnvelope,
    TraceEvent,
    trace_event,
)

type CommentEnvelope = TraceEnvelope[Comment]


class BrokerMessage(BaseModel):
    type: str
    channel: str
    data: str | int


class Viewer:
    def __init__(self, queue_size: int, cursor: Cursor | None, trace_context: TraceContext) -> None:
        self.queue: asyncio.Queue[CommentEnvelope | ControlEvent] = asyncio.Queue(queue_size)
        self.cursor = cursor
        self.trace_context = trace_context
        self.closed = False


@dataclass(slots=True, frozen=True)
class Topic:
    pubsub: PubSub
    viewers: set[Viewer]
    reader: asyncio.Task[None]
    unavailable: asyncio.Event


def cursor_key(cursor: Cursor) -> tuple[int, str]:
    return cursor.created_at_ns, cursor.comment_id


class Subscriptions:
    def __init__(self, settings: Settings, redis_client: Redis, tasks: asyncio.TaskGroup) -> None:
        self.settings = settings
        self.redis_client = redis_client
        self.tasks = tasks
        self.stats = GatewayStats(instance=settings.instance_id, region=settings.region)
        self.topics: dict[str, Topic] = {}
        self.viewers: dict[Viewer, tuple[str, Topic]] = {}
        self.lock = asyncio.Lock()
        self.closing = False

    def drop(self, envelope: CommentEnvelope, reason: str) -> None:
        self.stats.dropped += 1
        trace_event(
            TraceEvent.DROP,
            envelope.trace_context(),
            reason,
            comment_id=envelope.payload.comment_id,
        )

    def disconnect(self, viewer: Viewer, reason: str) -> None:
        if viewer.closed:
            return
        viewer.closed = True
        while not viewer.queue.empty():
            pending = viewer.queue.get_nowait()
            if isinstance(pending, TraceEnvelope):
                self.drop(pending, reason)
        viewer.queue.put_nowait(ControlEvent(reason=reason))
        trace_event(
            TraceEvent.STATE,
            viewer.trace_context,
            "viewer reconnect required",
            reason=reason,
        )

    async def join(self, stream_id: str, viewer: Viewer) -> None:
        async with self.lock:
            if self.closing:
                self.disconnect(viewer, "gateway_shutdown")
                return
            topic = self.topics.get(stream_id)
            if topic is None or topic.reader.done() or topic.unavailable.is_set():
                if topic is not None:
                    with suppress(asyncio.CancelledError):
                        await topic.reader
                pubsub = PubSub(self.redis_client.connection_pool)
                subscribed = False
                channel = f"comments:{self.settings.region}:{stream_id}"
                target = (
                    f"comments:{self.settings.region}:*"
                    if self.settings.broadcast_topics
                    else channel
                )
                try:
                    async with asyncio.timeout(5):
                        if self.settings.broadcast_topics:
                            await pubsub.psubscribe(target)
                        else:
                            await pubsub.subscribe(target)
                        acknowledgement = BrokerMessage.model_validate(
                            await pubsub.get_message(timeout=None)
                        )
                        expected = "psubscribe" if self.settings.broadcast_topics else "subscribe"
                        if acknowledgement.type != expected or acknowledgement.channel != target:
                            raise ValueError("missing Redis subscription acknowledgement")
                    trace_event(
                        TraceEvent.STATE,
                        viewer.trace_context,
                        "subscribed",
                        topic=target,
                        stream_id=stream_id,
                    )
                    viewers = {viewer}
                    unavailable = asyncio.Event()
                    reader = self.tasks.create_task(
                        self.read_topic(
                            pubsub, channel, viewers, viewer.trace_context, unavailable
                        ),
                        name=f"topic:{stream_id}",
                    )
                    topic = Topic(
                        pubsub=pubsub,
                        viewers=viewers,
                        reader=reader,
                        unavailable=unavailable,
                    )
                    self.topics[stream_id] = topic
                    subscribed = True
                finally:
                    if not subscribed:
                        with CancelScope(shield=True):
                            await pubsub.aclose()
            topic.viewers.add(viewer)
            self.viewers[viewer] = stream_id, topic

    async def leave(self, viewer: Viewer) -> None:
        async with self.lock:
            subscription = self.viewers.pop(viewer, None)
            if subscription is None:
                return
            stream_id, topic = subscription
            topic.viewers.discard(viewer)
            if not topic.viewers:
                if self.topics.get(stream_id) is topic:
                    del self.topics[stream_id]
                topic.reader.cancel()
                with suppress(asyncio.CancelledError):
                    await topic.reader
                await topic.pubsub.aclose()
                trace_event(
                    TraceEvent.STATE,
                    viewer.trace_context,
                    "unsubscribed",
                    stream_id=stream_id,
                )

    async def read_topic(
        self,
        pubsub: PubSub,
        channel: str,
        viewers: set[Viewer],
        trace_context: TraceContext,
        unavailable: asyncio.Event,
    ) -> None:
        reason = "gateway_shutdown"
        try:
            while True:
                incoming = cast(object, await pubsub.get_message(timeout=1))
                if incoming is None:
                    continue
                message = BrokerMessage.model_validate(incoming)
                if message.type in {"subscribe", "psubscribe"}:
                    reason = "redis_reconnected"
                    return
                if message.type not in {"message", "pmessage"}:
                    continue
                self.stats.received += 1
                if not isinstance(message.data, str):
                    raise TypeError("Redis comment payload must be JSON text")
                envelope = TraceEnvelope[Comment].model_validate_json(message.data)
                trace_event(TraceEvent.CONSUME, envelope.trace_context(), message.channel)
                if (
                    message.channel != channel
                    or channel != f"comments:{self.settings.region}:{envelope.payload.stream_id}"
                ):
                    self.drop(envelope, "irrelevant stream")
                    continue
                for viewer in tuple(viewers):
                    if viewer.closed:
                        continue
                    try:
                        viewer.queue.put_nowait(envelope)
                    except asyncio.QueueFull:
                        self.drop(envelope, "viewer_queue_full")
                        self.disconnect(viewer, "slow_consumer")
        except RedisError as error:
            reason = "redis_disconnected"
            trace_event(TraceEvent.ERROR, trace_context, reason, error=str(error))
        except (TypeError, ValueError) as error:
            reason = "invalid_broker_message"
            self.stats.dropped += 1
            trace_event(TraceEvent.DROP, trace_context, reason, error=str(error))
        finally:
            unavailable.set()
            for viewer in tuple(viewers):
                self.disconnect(viewer, reason)
            with CancelScope(shield=True):
                await pubsub.aclose()

    def snapshot_stats(self) -> GatewayStats:
        return self.stats.model_copy(
            update={
                "connections": len(self.viewers),
                "topics": sum(
                    not topic.reader.done() and not topic.unavailable.is_set()
                    for topic in self.topics.values()
                ),
            }
        )

    async def close(self) -> None:
        async with self.lock:
            self.closing = True
            for viewer in self.viewers:
                self.disconnect(viewer, "gateway_shutdown")
            for topic in self.topics.values():
                topic.reader.cancel()
            for topic in self.topics.values():
                with suppress(asyncio.CancelledError):
                    await topic.reader
                await topic.pubsub.aclose()
            self.topics.clear()
            self.viewers.clear()
