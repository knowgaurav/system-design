"""
End-to-end walkthrough of the 4 topics. Run:  python3 demo.py   (Python 3.12+)

Scenarios:
    1. 1:1 online delivery across two chat servers, with ✓ / ✓✓ / blue ticks
    2. Client retry with the same client_message_id -> stored once, delivered once
    3. Offline recipient -> push notification -> reconnect on another server -> ordered catch-up
    4. Heartbeat TTL expiry -> presence flips to offline with last_seen
    5. Group fan-out: small group goes direct, large group goes through the worker queue
    6. Cursor-based history pagination
"""

from __future__ import annotations

import asyncio
import logging
import uuid

from chat_server import (
    Backplane,
    ChatServer,
    ClientConnection,
    DeliveryDispatcher,
    NewMessageEvent,
    PushNotificationService,
    SendAckEvent,
    StatusEvent,
)
from group_fanout import GroupDirectory, HybridFanoutRouter
from message_store import MessageStore
from models import MessageStatus, RecipientType, SendRequest, SnowflakeIdGenerator, derive_conversation_id
from session_registry import SessionRegistry

TICK_LABELS = {MessageStatus.SENT: "✓", MessageStatus.DELIVERED: "✓✓", MessageStatus.READ: "✓✓ (blue)"}


class ManualClock:
    def __init__(self, start_at: float = 1_750_000_000.0) -> None:
        self._now = start_at

    def __call__(self) -> float:
        return self._now

    def advance(self, seconds: float) -> None:
        self._now += seconds


class SimulatedDevice:
    """A phone: reads frames off its socket, auto-acks new messages (✓✓), can mark them read."""

    def __init__(self, user_id: str, verbose: bool = True) -> None:
        self.user_id = user_id
        self.verbose = verbose
        self.server: ChatServer | None = None
        self.received_message_ids: list[int] = []
        self._seen_message_ids: set[int] = set()
        self._reader_task: asyncio.Task[None] | None = None

    async def connect(self, server: ChatServer) -> None:
        self.server = server
        connection = await server.connect(self.user_id)
        self._reader_task = asyncio.create_task(self._read_loop(connection))

    async def disconnect(self) -> None:
        if self.server is not None:
            self.server.disconnect(self.user_id)
        if self._reader_task is not None:
            self._reader_task.cancel()
        self.server = None

    async def send_text(self, recipient_id: str, content: str, client_message_id: str | None = None,
                        recipient_type: RecipientType = RecipientType.USER) -> int:
        if self.server is None:
            raise RuntimeError(f"{self.user_id} is not connected")
        request = SendRequest(
            sender_id=self.user_id,
            recipient_id=recipient_id,
            recipient_type=recipient_type,
            content=content,
            client_message_id=client_message_id or str(uuid.uuid4()),
        )
        message = await self.server.handle_send(request)
        return message.message_id

    async def mark_read(self, message_id: int) -> None:
        if self.server is not None:
            await self.server.handle_receipt(self.user_id, message_id, MessageStatus.READ)

    async def _read_loop(self, connection: ClientConnection) -> None:
        while True:
            event = await connection.outbox.get()
            match event:
                case NewMessageEvent(message=message):
                    if message.message_id in self._seen_message_ids:
                        continue
                    self._seen_message_ids.add(message.message_id)
                    self.received_message_ids.append(message.message_id)
                    if self.verbose:
                        print(f"   📱 {self.user_id} got  '{message.content}' from {message.sender_id}")
                    if self.server is not None:
                        await self.server.handle_receipt(self.user_id, message.message_id, MessageStatus.DELIVERED)
                case SendAckEvent(message_id=message_id, status=status):
                    if self.verbose:
                        print(f"   📱 {self.user_id} sees {TICK_LABELS[status]} for message {message_id}")
                case StatusEvent(message_id=message_id, status=status):
                    if self.verbose:
                        print(f"   📱 {self.user_id} sees {TICK_LABELS[status]} for message {message_id}")


async def settle() -> None:
    await asyncio.sleep(0.05)


def heading(title: str) -> None:
    print(f"\n{'=' * 70}\n{title}\n{'=' * 70}")


async def main() -> None:
    logging.basicConfig(level=logging.INFO, format="   [%(name)s] %(message)s")
    logging.getLogger("group_fanout").setLevel(logging.INFO)

    clock = ManualClock()
    sessions = SessionRegistry(ttl_seconds=60, clock=clock)
    store = MessageStore(SnowflakeIdGenerator(machine_id=1))
    backplane = Backplane()
    push_service = PushNotificationService()
    dispatcher = DeliveryDispatcher(sessions, backplane, push_service)
    groups = GroupDirectory()

    async with HybridFanoutRouter(dispatcher, direct_threshold=100, chunk_size=50, worker_count=3) as router:
        servers = [
            ChatServer(f"chat-{index}", sessions, store, backplane, dispatcher, groups, router)
            for index in range(1, 4)
        ]
        chat_1, chat_2, chat_3 = servers

        heading("1) 1:1 online delivery across servers")
        alice, bob, carol = SimulatedDevice("alice"), SimulatedDevice("bob"), SimulatedDevice("carol")
        await alice.connect(chat_1)
        await bob.connect(chat_2)
        first_id = await alice.send_text("bob", "Hey Bob!", client_message_id="cm-1")
        await settle()
        await bob.mark_read(first_id)
        await settle()

        heading("2) Retry with same client_message_id (network flake)")
        retry_id = await alice.send_text("bob", "Hey Bob!", client_message_id="cm-1")
        await settle()
        print(f"   same message_id? {retry_id == first_id} | bob received it {bob.received_message_ids.count(first_id)}x")

        heading("3) Offline recipient -> push -> reconnect on another server")
        offline_ids = [await alice.send_text("carol", text) for text in ("You there?", "Call me back")]
        await settle()
        await carol.connect(chat_3)
        await settle()
        print(f"   carol caught up in order: {carol.received_message_ids == offline_ids}")

        heading("4) Heartbeat TTL expiry -> presence")
        print(f"   bob before: {sessions.presence('bob')}")
        clock.advance(30)
        alice_alive = chat_1.heartbeat("alice") and chat_3.heartbeat("carol")
        clock.advance(45)
        print(f"   alice heartbeated at t+30s: {alice_alive} -> {sessions.presence('alice')}")
        print(f"   bob silent for 75s      -> {sessions.presence('bob')}")
        bob_retry_id = await alice.send_text("bob", "Still there?")
        await settle()
        print(f"   session expired, so message {bob_retry_id} went to push + bob's inbox (not lost)")
        await bob.disconnect()
        await bob.connect(chat_2)
        await settle()

        heading("5) Group fan-out: small (direct) vs large (queued workers)")
        groups.create_group("family", ["alice", "carol", "bob"])
        await alice.send_text("family", "Dinner at 8?", recipient_type=RecipientType.GROUP)
        await settle()

        chat_logger = logging.getLogger("chat_server")
        chat_logger.setLevel(logging.WARNING)
        crowd = [SimulatedDevice(f"user-{index:03d}", verbose=False) for index in range(149)]
        for index, device in enumerate(crowd):
            if index % 5 != 0:
                await device.connect(servers[index % 3])
        groups.create_group("conference", ["alice", *(device.user_id for device in crowd)])
        await alice.send_text("conference", "Keynote starts now", recipient_type=RecipientType.GROUP)
        await router.drain()
        await settle()
        online_receivers = sum(1 for device in crowd if device.received_message_ids)
        print(f"   direct fan-outs: {router.direct_fanout_count} | queued chunks: {router.queued_chunk_count}")
        print(f"   online members delivered: {online_receivers}/{len(crowd)} (offline ones got push + inbox)")
        print(f"   push notifications sent so far: {len(push_service.sent_notifications)}")
        chat_logger.setLevel(logging.INFO)

        heading("6) Cursor-based history pagination (alice <-> carol)")
        for index in range(5):
            await carol.send_text("alice", f"history message {index}")
        await settle()
        conversation_id = derive_conversation_id("alice", "carol", RecipientType.USER)
        cursor: str | None = None
        page_number = 1
        while True:
            page = store.fetch_page(conversation_id, cursor=cursor, limit=3)
            print(f"   page {page_number}: {[message.content for message in page.messages]} has_more={page.has_more}")
            if not page.has_more:
                break
            cursor, page_number = page.next_cursor, page_number + 1

        for device in [alice, bob, carol, *crowd]:
            await device.disconnect()


if __name__ == "__main__":
    asyncio.run(main())
