"""Message Queue (chapter section 3.3): Redis Streams carry edits in, Pub/Sub carries edits out."""

from collections.abc import AsyncIterator
from typing import cast
from zlib import crc32

from redis.asyncio import Redis
from redis.asyncio.client import PubSub

from design_google_docs.models import EditCommand, ServerEvent
from design_google_docs.tracing import TraceContext, TraceEnvelope, TraceEvent, trace_event

COLLABORATION_SERVICE_COUNT = 2

type StreamEntries = list[tuple[str, dict[str, str]]]
type StreamReadResult = list[tuple[str, StreamEntries]] | None


def queue_name_for_document(document_id: str) -> str:
    collaboration_service_index = crc32(document_id.encode()) % COLLABORATION_SERVICE_COUNT
    return f"docs:edits:{collaboration_service_index}"


def topic_name_for_document(document_id: str) -> str:
    return f"docs:events:{document_id}"


# redis-py leaves optional keyword arguments untyped, so the casts and pyright ignores below live here only.
class MessageQueue:
    def __init__(self, redis_client: Redis) -> None:
        self.redis_client = redis_client

    async def add_edit_command(self, command: EditCommand, trace_context: TraceContext) -> str:
        queue_name = queue_name_for_document(command.document_id)
        envelope = TraceEnvelope[EditCommand].wrap(command, trace_context)
        await self.redis_client.xadd(queue_name, {"envelope": envelope.model_dump_json()})
        trace_event(TraceEvent.ENQUEUE, trace_context, queue_name, kind=str(command.operation.type))
        return queue_name

    async def read_last_entry_id(self, queue_name: str) -> str:
        entries = cast(StreamEntries, await self.redis_client.xrevrange(queue_name, count=1))
        if not entries:
            return "0-0"
        return entries[0][0]

    async def read_edit_commands(
        self, queue_name: str, after_entry_id: str
    ) -> list[tuple[str, TraceEnvelope[EditCommand]]]:
        result = cast(
            StreamReadResult, await self.redis_client.xread({queue_name: after_entry_id}, count=20, block=500)
        )
        edit_commands: list[tuple[str, TraceEnvelope[EditCommand]]] = []
        for _, entries in result or []:
            for entry_id, fields in entries:
                envelope = TraceEnvelope[EditCommand].model_validate_json(fields["envelope"])
                edit_commands.append((entry_id, envelope))
        return edit_commands

    async def publish_event(self, topic_name: str, event: ServerEvent, trace_context: TraceContext) -> None:
        envelope = TraceEnvelope[ServerEvent].wrap(event, trace_context)
        await self.redis_client.publish(topic_name, envelope.model_dump_json())  # pyright: ignore[reportUnknownMemberType]
        trace_event(TraceEvent.PUBLISH, trace_context, topic_name, kind=str(event.action))

    async def subscribe_to_topic(self, topic_name: str) -> PubSub:
        subscription = self.redis_client.pubsub()  # pyright: ignore[reportUnknownMemberType]
        await subscription.subscribe(topic_name)
        await subscription.get_message(ignore_subscribe_messages=False, timeout=2)
        return subscription

    async def listen_for_events(self, subscription: PubSub) -> AsyncIterator[TraceEnvelope[ServerEvent]]:
        messages = cast(AsyncIterator[dict[str, str]], subscription.listen())  # pyright: ignore[reportUnknownMemberType]
        async for message in messages:
            if message["type"] == "message":
                yield TraceEnvelope[ServerEvent].model_validate_json(message["data"])
