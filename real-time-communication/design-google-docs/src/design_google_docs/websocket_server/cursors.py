"""WebSocket Server: live cursor flow (chapter section 4.4).

Live cursor flow:
1. receive_cursor_update                  store the user's session record, which expires when the user goes idle
2. broadcast_cursor_to_document_clients   publish the cursor so every client of the document sees it
"""

from design_google_docs.message_queue import topic_name_for_document
from design_google_docs.models import ClientMessage, ServerAction, ServerEvent, SessionRecord
from design_google_docs.tracing import TraceContext, TraceEvent, trace_event
from design_google_docs.websocket_server.session import ClientSession
from design_google_docs.wiring import settings


async def receive_cursor_update(session: ClientSession, message: ClientMessage, trace_context: TraceContext) -> None:
    """Live cursor flow, step 1: store the session record, which expires when the user goes idle."""
    record = SessionRecord(
        document_id=session.document_id,
        user_id=session.user_id,
        cursor_position=message.cursor_position,
        permission=session.permission,
    )
    session_key = await session.resources.caching_layer.write_session_record(record, settings.session_ttl_seconds)
    trace_event(TraceEvent.WRITE, trace_context, session_key, ttl_seconds=settings.session_ttl_seconds)
    await broadcast_cursor_to_document_clients(session, message, trace_context)


async def broadcast_cursor_to_document_clients(
    session: ClientSession, message: ClientMessage, trace_context: TraceContext
) -> None:
    """Live cursor flow, step 2: publish the cursor so every client of the document sees it."""
    event = ServerEvent(
        action=ServerAction.CURSOR_BROADCAST, user_id=session.user_id, cursor_position=message.cursor_position
    )
    topic_name = topic_name_for_document(session.document_id)
    await session.resources.message_queue.publish_event(topic_name, event, trace_context)
