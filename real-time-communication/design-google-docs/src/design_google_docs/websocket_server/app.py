"""WebSocket Server: persistent connections and the edit flow (chapter sections 3.2, 3).

Connection flow:
1. open_document_connection     read the document, subscribe to its topic, and send the state
2. receive_client_messages      read each message the client sends and route it

Flow of a single edit, steps 2, 3, and 5 (cursor flow: cursors.py):
3. receive_edit_operation               step 2  accept the operation if the user may edit
4. forward_operation_to_message_queue   step 3  put the operation on the message queue
5. push_operations_to_document_clients  step 5  push each committed operation to this server's client
"""

import asyncio

from fastapi import FastAPI, WebSocket
from redis.asyncio.client import PubSub

from design_google_docs.message_queue import topic_name_for_document
from design_google_docs.models import (
    ClientAction,
    ClientMessage,
    DocumentContent,
    EditCommand,
    Permission,
    ServerAction,
    ServerEvent,
)
from design_google_docs.tracing import (
    TraceContext,
    TraceEnvelope,
    TraceEvent,
    TraceMiddleware,
    trace_event,
    traced_request,
)
from design_google_docs.websocket_server.cursors import receive_cursor_update
from design_google_docs.websocket_server.session import ClientSession, send_server_event
from design_google_docs.wiring import TraceDependency, WebSocketResourcesDependency, build_lifespan, settings

EDITING_PERMISSIONS = (Permission.OWNER, Permission.EDITOR)

app = FastAPI(title="WebSocket Server", lifespan=build_lifespan("websocket_server"))
app.add_middleware(TraceMiddleware)


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "instance": settings.instance_id}


@app.websocket("/collaborate/{document_id}")
async def open_document_connection(
    websocket: WebSocket,
    document_id: str,
    user_id: str,
    resources: WebSocketResourcesDependency,
    trace_context: TraceDependency,
) -> None:
    """Connection flow, step 1: read the document, subscribe to its topic, and send the state."""
    topic_name = topic_name_for_document(document_id)
    subscription = await resources.message_queue.subscribe_to_topic(topic_name)
    trace_event(TraceEvent.STATE, trace_context, f"subscribed {topic_name}")
    headers = {"x-user-id": user_id}
    path = f"/documents/{document_id}/content"
    response = await traced_request(resources.http_client, "GET", path, trace_context, extra_headers=headers)
    document_content = DocumentContent.model_validate(response.json())
    await websocket.accept()
    session = ClientSession(websocket, resources, document_id, user_id, document_content.permission)
    state_event = ServerEvent(action=ServerAction.STATE, document_content=document_content)
    await send_server_event(session, state_event, trace_context)
    pusher = asyncio.create_task(push_operations_to_document_clients(session, subscription))
    try:
        await receive_client_messages(session)
    finally:
        pusher.cancel()
        await subscription.aclose()


async def receive_client_messages(session: ClientSession) -> None:
    """Connection flow, step 2: read each message the client sends and route it by action."""
    async for text in session.websocket.iter_text():
        envelope = TraceEnvelope[ClientMessage].model_validate_json(text)
        trace_context = envelope.trace_context()
        trace_event(TraceEvent.RECV, trace_context, f"WebSocket {envelope.payload.action} from {session.user_id}")
        if envelope.payload.action == ClientAction.EDIT:
            await receive_edit_operation(session, envelope.payload, trace_context)
        else:
            await receive_cursor_update(session, envelope.payload, trace_context)


async def receive_edit_operation(session: ClientSession, message: ClientMessage, trace_context: TraceContext) -> None:
    """Edit flow, step 2: accept the operation when the user may edit, otherwise reject it."""
    if session.permission not in EDITING_PERMISSIONS:
        trace_event(TraceEvent.REJECT, trace_context, f"{session.user_id} is a {session.permission}")
        rejection = ServerEvent(action=ServerAction.REJECTED, reason=f"{session.permission} cannot edit")
        await send_server_event(session, rejection, trace_context)
        return
    await forward_operation_to_message_queue(session, message, trace_context)


async def forward_operation_to_message_queue(
    session: ClientSession, message: ClientMessage, trace_context: TraceContext
) -> None:
    """Edit flow, step 3: put the operation on the message queue of its document."""
    command = EditCommand(
        document_id=session.document_id,
        user_id=session.user_id,
        operation=message.operation,
        client_version=message.client_version,
    )
    await session.resources.message_queue.add_edit_command(command, trace_context)


async def push_operations_to_document_clients(session: ClientSession, subscription: PubSub) -> None:
    """Edit flow, step 5: push every event of the document topic to this server's client."""
    topic_name = topic_name_for_document(session.document_id)
    async for envelope in session.resources.message_queue.listen_for_events(subscription):
        trace_context = envelope.trace_context()
        trace_event(TraceEvent.CONSUME, trace_context, topic_name)
        await send_server_event(session, envelope.payload, trace_context)
