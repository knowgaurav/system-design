"""Editor client: local echo and the client side of the edit flow (chapter sections 6.1 and 7.1)."""

import asyncio

from documents_client import DocumentsClient
from pending_edits import PendingEdits
from websockets.asyncio.client import ClientConnection, connect

from design_google_docs.models import (
    ClientAction,
    ClientMessage,
    CommittedOperation,
    Operation,
    OperationType,
    ServerAction,
    ServerEvent,
)
from design_google_docs.operational_transformation import apply_operation
from design_google_docs.tracing import TraceContext, TraceEnvelope, TraceEvent, new_trace, trace_event, trace_headers

WEBSOCKET_SERVERS = {"1": "ws://127.0.0.1:8101", "2": "ws://127.0.0.1:8102"}
WAIT_SECONDS = 10


class EditorClient:
    def __init__(self, documents: DocumentsClient, document_id: str, server: str, parent: TraceContext) -> None:
        self.documents = documents
        self.document_id = document_id
        self.user_id = documents.user_id
        self.websocket_server = WEBSOCKET_SERVERS[server]
        self.parent = parent
        self.confirmed_content = ""
        self.server_version = 0
        self.pending = PendingEdits()
        self.cursors: dict[str, int] = {}
        self.rejections: list[str] = []
        self.is_inflight = False
        self.websocket: ClientConnection | None = None
        self.receiver: asyncio.Task[None] | None = None

    @property
    def content(self) -> str:
        return self.pending.apply_to(self.confirmed_content)

    async def connect(self) -> None:
        """Open the WebSocket. After being offline, pull what others wrote, then push our queue."""
        trace_context = new_trace(sampled=True, parent=self.parent)
        url = f"{self.websocket_server}/collaborate/{self.document_id}?user_id={self.user_id}"
        self.websocket = await connect(url, additional_headers=trace_headers(trace_context))
        state = TraceEnvelope[ServerEvent].model_validate_json(await self.websocket.recv()).payload
        if state.document_content is not None and self.server_version == 0:
            self.confirmed_content = state.document_content.content
            self.server_version = state.document_content.version
        self.receiver = asyncio.create_task(self.receive_events(self.websocket))
        await self.pull_missed_operations()
        await self.send_next_edit()

    async def pull_missed_operations(self) -> None:
        """Offline sync, step 2: fetch the operations committed while this client was away."""
        for committed in await self.documents.list_versions(self.document_id, self.server_version):
            self.accept_committed_operation(committed)

    async def disconnect(self) -> None:
        if self.receiver is not None:
            self.receiver.cancel()
        if self.websocket is not None:
            await self.websocket.close()
        self.receiver = None
        self.websocket = None
        self.is_inflight = False

    async def receive_events(self, websocket: ClientConnection) -> None:
        async for text in websocket:
            envelope = TraceEnvelope[ServerEvent].model_validate_json(text)
            event = envelope.payload
            trace_event(TraceEvent.RECV, envelope.trace_context(), f"{self.user_id} got {event.action}")
            await self.handle_event(event)

    async def handle_event(self, event: ServerEvent) -> None:
        if event.action == ServerAction.EDIT_BROADCAST and event.committed is not None:
            self.accept_committed_operation(event.committed)
            await self.send_next_edit()
        elif event.action == ServerAction.CURSOR_BROADCAST:
            self.cursors[event.user_id] = event.cursor_position
        elif event.action == ServerAction.REJECTED:
            self.rejections.append(event.reason)
            self.pending.remove_oldest()
            self.is_inflight = False

    def accept_committed_operation(self, committed: CommittedOperation) -> None:
        """Edit flow, step 6: apply a committed operation, rebasing our pending edits over it."""
        if committed.server_version <= self.server_version:
            return
        if committed.user_id == self.user_id and self.is_inflight:
            self.pending.remove_oldest()
            self.is_inflight = False
        else:
            self.pending.rebase_over(committed.operation)
        self.confirmed_content = apply_operation(self.confirmed_content, committed.operation)
        self.server_version = committed.server_version

    async def insert(self, position: int, text: str) -> None:
        """Edit flow, step 1: the user types. Show it at once, then queue the operation."""
        await self.queue_edit(Operation(type=OperationType.INSERT, position=position, content=text))

    async def queue_edit(self, operation: Operation) -> None:
        trace_context = new_trace(sampled=True, parent=self.parent)
        self.pending.add(operation, trace_context)
        trace_event(TraceEvent.STATE, trace_context, f"{self.user_id} local echo {operation.type} -> {self.content!r}")
        await self.send_next_edit()

    async def send_next_edit(self) -> None:
        """Edit flow, step 2: send the oldest pending edit, one at a time, while connected."""
        if self.is_inflight or not self.pending or self.websocket is None:
            return
        edit = self.pending.oldest()
        message = ClientMessage(action=ClientAction.EDIT, operation=edit.operation, client_version=self.server_version)
        self.is_inflight = True
        trace_event(TraceEvent.SEND, edit.trace_context, f"{self.user_id} sends {edit.operation.type}")
        await self.websocket.send(TraceEnvelope[ClientMessage].wrap(message, edit.trace_context).model_dump_json())

    async def send_cursor(self, position: int) -> None:
        trace_context = new_trace(sampled=True, parent=self.parent)
        message = ClientMessage(action=ClientAction.CURSOR_UPDATE, cursor_position=position)
        assert self.websocket is not None
        await self.websocket.send(TraceEnvelope[ClientMessage].wrap(message, trace_context).model_dump_json())

    async def wait_for_version(self, version: int) -> None:
        async with asyncio.timeout(WAIT_SECONDS):
            while self.server_version < version or self.pending:
                await asyncio.sleep(0.01)

    async def wait_for_cursor(self, user_id: str, position: int) -> None:
        async with asyncio.timeout(WAIT_SECONDS):
            while self.cursors.get(user_id) != position:
                await asyncio.sleep(0.01)

    async def wait_for_rejection(self) -> None:
        async with asyncio.timeout(WAIT_SECONDS):
            while not self.rejections:
                await asyncio.sleep(0.01)
