"""
Topic 3: Real-time routing + delivery guarantees (the core 1:1 flow).

    sender --WS--> ChatServer-1 --persist--> MessageStore         (✓  sent)
                        |-- SessionRegistry: "where is bob?" -> chat-2
                        |-- Backplane --> ChatServer-2 --WS--> bob
    bob --ACK--> ChatServer-2 --> receipt + marker --> Backplane --> sender (✓✓ delivered / blue = read)
    bob offline -> message stays in his inbox + push notification; on reconnect: catch-up from marker.

Guarantee: at-least-once delivery (redeliver anything after the marker) + dedupe by message_id on
the client = effectively-once. Ordering: server-assigned, time-ordered message_id.

Real infra:
    - ClientConnection : a WebSocket (FastAPI/Starlette, or Erlang/Elixir like WhatsApp) behind an L4
                         load balancer; ~50k sockets per tuned node; long polling as fallback.
    - Backplane        : gRPC between chat servers, or Redis Pub/Sub / NATS channel per server_id.
                         Avoids a full mesh of thousands of servers addressing each other directly.
    - PushNotification : Kafka topic 'offline-delivery' keyed by recipient_id (per-user ordering),
                         consumers call APNs / FCM; honour mute & quiet hours; collapse per chat.
"""

from __future__ import annotations

import asyncio
import logging
from collections import defaultdict
from collections.abc import Sequence
from dataclasses import dataclass, field
from typing import Protocol

from message_store import MessageStore
from models import Message, MessageStatus, RecipientType, SendRequest, derive_conversation_id
from session_registry import SessionRegistry

logger = logging.getLogger(__name__)


@dataclass(frozen=True, slots=True)
class NewMessageEvent:
    message: Message


@dataclass(frozen=True, slots=True)
class SendAckEvent:
    client_message_id: str
    message_id: int
    status: MessageStatus


@dataclass(frozen=True, slots=True)
class StatusEvent:
    message_id: int
    status: MessageStatus


type ServerEvent = NewMessageEvent | SendAckEvent | StatusEvent


@dataclass(slots=True)
class ClientConnection:
    """Stand-in for one WebSocket. outbox = frames the server will write to the socket."""

    user_id: str
    outbox: asyncio.Queue[ServerEvent] = field(default_factory=asyncio.Queue)


@dataclass(frozen=True, slots=True)
class DispatchReport:
    server_batches: int
    offline_user_ids: list[str]


class MembershipLookup(Protocol):
    def members_of(self, group_id: str) -> list[str]: ...


class GroupRouter(Protocol):
    async def route(self, message: Message, recipient_ids: Sequence[str]) -> None: ...


class PushNotificationService:
    def __init__(self) -> None:
        self.sent_notifications: list[tuple[str, int]] = []

    def notify(self, user_id: str, message: Message) -> None:
        self.sent_notifications.append((user_id, message.message_id))
        logger.info("PUSH  -> %s: 'New message from %s'", user_id, message.sender_id)


class Backplane:
    def __init__(self) -> None:
        self._servers: dict[str, ChatServer] = {}

    def register(self, server: ChatServer) -> None:
        self._servers[server.server_id] = server

    async def forward(self, server_id: str, recipient_ids: Sequence[str], event: ServerEvent) -> list[str]:
        """Returns recipients the target server could NOT reach (stale session, or server crashed)."""
        server = self._servers.get(server_id)
        if server is None:
            return list(recipient_ids)
        return server.deliver_local(recipient_ids, event)


class DeliveryDispatcher:
    """
    Shared by chat servers (direct fan-out) and fan-out workers (queued fan-out).
    Batches recipients BY SERVER: 1 network call per server, not per recipient.
    """

    def __init__(self, sessions: SessionRegistry, backplane: Backplane, push_service: PushNotificationService) -> None:
        self._sessions = sessions
        self._backplane = backplane
        self._push_service = push_service

    async def dispatch(self, message: Message, recipient_ids: Sequence[str]) -> DispatchReport:
        recipients_by_server: dict[str, list[str]] = defaultdict(list)
        offline_user_ids: list[str] = []
        for user_id, server_id in self._sessions.locate_many(recipient_ids).items():
            if server_id is None:
                offline_user_ids.append(user_id)
            else:
                recipients_by_server[server_id].append(user_id)

        event = NewMessageEvent(message)
        async with asyncio.TaskGroup() as task_group:
            forward_tasks = [
                task_group.create_task(self._backplane.forward(server_id, user_ids, event))
                for server_id, user_ids in recipients_by_server.items()
            ]
        offline_user_ids.extend(user_id for task in forward_tasks for user_id in task.result())

        for user_id in offline_user_ids:
            self._push_service.notify(user_id, message)
        return DispatchReport(len(recipients_by_server), offline_user_ids)


class ChatServer:
    def __init__(
        self,
        server_id: str,
        sessions: SessionRegistry,
        store: MessageStore,
        backplane: Backplane,
        dispatcher: DeliveryDispatcher,
        membership: MembershipLookup | None = None,
        group_router: GroupRouter | None = None,
    ) -> None:
        self.server_id = server_id
        self._sessions = sessions
        self._store = store
        self._backplane = backplane
        self._dispatcher = dispatcher
        self._membership = membership
        self._group_router = group_router
        self._connections: dict[str, ClientConnection] = {}
        backplane.register(self)

    async def connect(self, user_id: str) -> ClientConnection:
        """WebSocket handshake: register session, then replay everything after the user's marker."""
        connection = ClientConnection(user_id)
        self._connections[user_id] = connection
        self._sessions.register(user_id, self.server_id)
        pending_messages = self._store.fetch_undelivered(user_id)
        for message in pending_messages:
            connection.outbox.put_nowait(NewMessageEvent(message))
        logger.info("CONN  %s -> %s (catch-up: %d pending)", user_id, self.server_id, len(pending_messages))
        return connection

    def disconnect(self, user_id: str) -> None:
        self._connections.pop(user_id, None)
        self._sessions.unregister(user_id, self.server_id)

    def heartbeat(self, user_id: str) -> bool:
        return self._sessions.heartbeat(user_id, self.server_id)

    async def handle_send(self, request: SendRequest) -> Message:
        conversation_id = derive_conversation_id(request.sender_id, request.recipient_id, request.recipient_type)
        recipient_ids = self._resolve_recipients(request)
        result = self._store.persist(request, conversation_id, recipient_ids)
        message = result.message
        self.deliver_local(
            [request.sender_id], SendAckEvent(request.client_message_id, message.message_id, MessageStatus.SENT)
        )
        if result.is_duplicate:
            logger.info("DEDUP client retry %s -> existing message %d", request.client_message_id, message.message_id)
            return message

        if request.recipient_type is RecipientType.GROUP and self._group_router is not None:
            await self._group_router.route(message, recipient_ids)
        else:
            await self._dispatcher.dispatch(message, recipient_ids)
        return message

    async def handle_receipt(self, user_id: str, message_id: int, status: MessageStatus) -> None:
        message = self._store.get(message_id)
        if message is None:
            return
        # Clients ack cumulatively (in order, like TCP), so moving the marker to this ID never skips a message.
        self._store.advance_marker(user_id, message_id)
        new_aggregate_status = self._store.apply_receipt(message_id, user_id, status)
        if new_aggregate_status is None:
            return
        sender_server_id = self._sessions.locate(message.sender_id)
        if sender_server_id is None:
            return
        await self._backplane.forward(
            sender_server_id, [message.sender_id], StatusEvent(message_id, new_aggregate_status)
        )

    def deliver_local(self, recipient_ids: Sequence[str], event: ServerEvent) -> list[str]:
        unreachable_user_ids: list[str] = []
        for user_id in recipient_ids:
            connection = self._connections.get(user_id)
            if connection is None:
                unreachable_user_ids.append(user_id)
            else:
                connection.outbox.put_nowait(event)
        return unreachable_user_ids

    def _resolve_recipients(self, request: SendRequest) -> list[str]:
        if request.recipient_type is RecipientType.USER:
            return [request.recipient_id]
        if self._membership is None:
            raise RuntimeError("group messaging needs a MembershipLookup")
        members = self._membership.members_of(request.recipient_id)
        if request.sender_id not in members:
            raise PermissionError(f"{request.sender_id} is not a member of {request.recipient_id}")
        return [member_id for member_id in members if member_id != request.sender_id]
