"""SSE gateway: Receiving a Comment and Fanout Optimization."""

import asyncio
from collections.abc import AsyncGenerator, AsyncIterator
from contextlib import asynccontextmanager, suppress
from dataclasses import dataclass, field
from typing import Annotated, cast

import httpx
from fastapi import Depends, FastAPI, Header, Request
from fastapi.sse import EventSourceResponse, ServerSentEvent
from redis.asyncio import Redis
from redis.asyncio.client import PubSub
from redis.exceptions import RedisError

from design_live_comments.broker import connect_broker, open_subscription, ping_broker
from design_live_comments.models import (
    Comment,
    ControlEvent,
    Cursor,
    DeliveryBatch,
    GatewayStats,
    Health,
    HistoryPage,
)
from design_live_comments.settings import Settings
from design_live_comments.tracing import (
    TraceContext,
    TraceEnvelope,
    TraceEvent,
    TraceMiddleware,
    configure_tracing,
    get_trace_context,
    trace_event,
    traced_request,
)


@dataclass(slots=True, eq=False)
class Viewer:
    queue: asyncio.Queue[TraceEnvelope[Comment]]
    failed: str = ""


@dataclass(slots=True)
class Topic:
    subscription: PubSub
    viewers: set[Viewer] = field(default_factory=set[Viewer])
    task: asyncio.Task[None] | None = None


class Gateway:
    def __init__(self, settings: Settings, broker: Redis, http: httpx.AsyncClient) -> None:
        self.settings, self.broker, self.http = settings, broker, http
        self.topics: dict[str, Topic] = {}
        self.lock = asyncio.Lock()
        self.stats = GatewayStats(instance=settings.instance_id, region=settings.region)

    async def attach(self, stream_id: str, trace: TraceContext) -> Viewer:
        async with self.lock:
            if stream_id not in self.topics:
                subscription = open_subscription(self.broker)
                channel = f"comments:{self.settings.region}:{stream_id}"
                if self.settings.broadcast_topics:
                    await subscription.psubscribe(f"comments:{self.settings.region}:*")
                else:
                    await subscription.subscribe(channel)
                async with asyncio.timeout(5):
                    while await subscription.get_message(timeout=1) is None:
                        pass
                topic = Topic(subscription)
                self.topics[stream_id] = topic
                topic.task = asyncio.create_task(self.consume(stream_id, topic))
                trace_event(TraceEvent.STATE, trace, f"subscribed {channel}")
            viewer = Viewer(asyncio.Queue(self.settings.viewer_queue_size))
            self.topics[stream_id].viewers.add(viewer)
            self.stats.connections += 1
            self.stats.topics = len(self.topics)
            return viewer

    async def detach(self, stream_id: str, viewer: Viewer, trace: TraceContext) -> None:
        async with self.lock:
            topic = self.topics[stream_id]
            topic.viewers.discard(viewer)
            self.stats.connections -= 1
            if not topic.viewers:
                if topic.task is not None:
                    topic.task.cancel()
                    with suppress(asyncio.CancelledError):
                        await topic.task
                await topic.subscription.aclose()
                del self.topics[stream_id]
                trace_event(TraceEvent.STATE, trace, f"unsubscribed stream={stream_id}")
            self.stats.topics = len(self.topics)

    async def consume(self, stream_id: str, topic: Topic) -> None:
        try:
            while True:
                message = cast(
                    dict[str, str] | None,
                    await topic.subscription.get_message(ignore_subscribe_messages=True, timeout=1),
                )
                if message is None:
                    continue
                envelope = TraceEnvelope[Comment].model_validate_json(message["data"])
                self.stats.received += 1
                trace_event(
                    TraceEvent.CONSUME,
                    envelope.trace_context(),
                    f"regional stream={envelope.payload.stream_id}",
                )
                if envelope.payload.stream_id != stream_id:
                    self.stats.dropped += 1
                    trace_event(
                        TraceEvent.DROP, envelope.trace_context(), "no viewers of this stream"
                    )
                    continue
                for viewer in tuple(topic.viewers):
                    try:
                        viewer.queue.put_nowait(envelope)
                    except asyncio.QueueFull:
                        viewer.failed = "slow consumer; reconnect with Last-Event-ID"
                        trace_event(TraceEvent.DROP, envelope.trace_context(), "viewer queue full")
        except RedisError as error:
            for viewer in topic.viewers:
                viewer.failed = f"broker disconnected: {type(error).__name__}"

    async def history(
        self, stream_id: str, after: str, trace: TraceContext, through: str | None = None
    ) -> HistoryPage:
        params = {"after": after, "limit": "20"}
        if through is not None:
            params["through"] = through
        response = await traced_request(
            self.http,
            "GET",
            f"{self.settings.comment_api_url}/v1/streams/{stream_id}/comments",
            trace,
            params=params,
        )
        response.raise_for_status()
        return HistoryPage.model_validate_json(response.content)

    def frame(self, comments: list[TraceEnvelope[Comment]]) -> ServerSentEvent:
        self.stats.frames += 1
        self.stats.delivered += len(comments)
        for envelope in comments:
            trace_event(TraceEvent.DELIVER, envelope.trace_context(), "SSE comment", recipients=1)
        return ServerSentEvent(
            event="comments",
            id=Cursor.for_comment(comments[-1].payload).encode(),
            data=DeliveryBatch(comments=comments),
        )

    async def batch(self, viewer: Viewer) -> list[TraceEnvelope[Comment]]:
        async with asyncio.timeout(5):
            first = await viewer.queue.get()
        comments = [first]
        deadline = asyncio.get_running_loop().time() + self.settings.batch_window_ms / 1000
        while len(comments) < self.settings.batch_size:
            remaining = deadline - asyncio.get_running_loop().time()
            if remaining <= 0:
                break
            try:
                async with asyncio.timeout(remaining):
                    comments.append(await viewer.queue.get())
            except TimeoutError:
                break
        return comments


@asynccontextmanager
async def lifespan(application: FastAPI) -> AsyncGenerator[None]:
    settings = Settings()
    configure_tracing("gateway", settings.instance_id)
    async with (
        connect_broker(settings.redis_url) as broker,
        httpx.AsyncClient(timeout=10) as http,
    ):
        gateway = Gateway(settings, broker, http)
        application.state.gateway = gateway
        await ping_broker(broker)
        yield
        for topic in gateway.topics.values():
            if topic.task is not None:
                topic.task.cancel()
                with suppress(asyncio.CancelledError):
                    await topic.task
            await topic.subscription.aclose()


app = FastAPI(lifespan=lifespan)
app.add_middleware(TraceMiddleware)


def get_gateway(request: Request) -> Gateway:
    return cast(Gateway, request.app.state.gateway)


type GatewayDependency = Annotated[Gateway, Depends(get_gateway)]
type RequestTrace = Annotated[TraceContext, Depends(get_trace_context)]


@app.get("/health")
async def health(gateway: GatewayDependency) -> Health:
    await ping_broker(gateway.broker)
    return Health()


@app.get("/stats")
async def stats(gateway: GatewayDependency) -> GatewayStats:
    return gateway.stats


@app.get("/v1/streams/{stream_id}/comments/subscribe", response_class=EventSourceResponse)
async def subscribe(
    stream_id: str,
    gateway: GatewayDependency,
    trace: RequestTrace,
    last_event_id: Annotated[str | None, Header()] = None,
    after: str | None = None,
) -> AsyncIterator[ServerSentEvent]:
    viewer = await gateway.attach(stream_id, trace)
    try:
        raw_cursor = last_event_id or after
        page = await gateway.history(stream_id, raw_cursor or "0", trace)
        high_water = page.high_water
        cursor = (
            Cursor.decode(high_water, stream_id)
            if raw_cursor is None
            else (
                Cursor(stream_id=stream_id)
                if raw_cursor == "0"
                else Cursor.decode(raw_cursor, stream_id)
            )
        )
        yield ServerSentEvent(event="ready", data=ControlEvent(reason="subscribed"), retry=1000)
        if raw_cursor is not None:
            while True:
                if viewer.failed:
                    break
                if page.comments:
                    cursor = Cursor.for_comment(page.comments[-1].payload)
                    yield gateway.frame(page.comments)
                if page.next_pagination_token is None:
                    break
                page = await gateway.history(
                    stream_id, page.next_pagination_token, trace, high_water
                )
        while not viewer.failed:
            try:
                batch = await gateway.batch(viewer)
            except TimeoutError:
                yield ServerSentEvent(comment="heartbeat")
                continue
            unique = {
                envelope.payload.comment_id: envelope
                for envelope in batch
                if (envelope.payload.created_at_ns, envelope.payload.comment_id)
                > (cursor.created_at_ns, cursor.comment_id)
            }
            comments = sorted(
                unique.values(),
                key=lambda envelope: (envelope.payload.created_at_ns, envelope.payload.comment_id),
            )
            if comments:
                cursor = Cursor.for_comment(comments[-1].payload)
                yield gateway.frame(comments)
        yield ServerSentEvent(event="reconnect", data=ControlEvent(reason=viewer.failed))
    except (ValueError, httpx.HTTPStatusError, RedisError) as error:
        trace_event(TraceEvent.ERROR, trace, type(error).__name__)
        yield ServerSentEvent(event="reconnect", data=ControlEvent(reason=str(error)))
    finally:
        await asyncio.shield(gateway.detach(stream_id, viewer, trace))
