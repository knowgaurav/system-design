"""WebSocket Server: one connected client (chapter section 3.2)."""

from dataclasses import dataclass

from fastapi import WebSocket

from design_google_docs.models import Permission, ServerEvent
from design_google_docs.tracing import TraceContext, TraceEnvelope, TraceEvent, trace_event
from design_google_docs.wiring import Resources


@dataclass(slots=True, frozen=True)
class ClientSession:
    websocket: WebSocket
    resources: Resources
    document_id: str
    user_id: str
    permission: Permission


async def send_server_event(session: ClientSession, event: ServerEvent, trace_context: TraceContext) -> None:
    """Edit flow, step 5 helper: send one event over the client's WebSocket."""
    envelope = TraceEnvelope[ServerEvent].wrap(event, trace_context)
    await session.websocket.send_text(envelope.model_dump_json())
    trace_event(TraceEvent.DELIVER, trace_context, f"{event.action} -> {session.user_id}")
