"""Messaging Service: Flow 4 — 1-on-1 Messaging with Online Routing and Offline Fallback (sections 3.4, 4.4).

Flow 4 steps (Messaging Service):
1. send_match_message          accept a chat message for a match and run steps 2–4
2. validate_active_match       verify sender and recipient share an active match (reject non-matches)
3. persist_chat_message        write time-ordered message row partitioned by match_id
4. route_message_to_recipient  publish to recipient's WebSocket Gateway if online, else call Notification Service
5. fetch_conversation_history  return chronological messages for reconnect catch-up
"""

from fastapi import APIRouter, HTTPException, status

from design_tinder.models import ChatMessage, MatchRecord, MessageRequest, MessageStatus, RealtimeEvent
from design_tinder.tracing import TraceContext, TraceEvent, trace_event, traced_request
from design_tinder.wiring import ResourcesDependency, ServiceResources, TraceDependency, create_service_app

router = APIRouter()


@router.post("/matches/{match_id}/messages", status_code=status.HTTP_201_CREATED)
async def send_match_message(
    match_id: str, request: MessageRequest, resources: ResourcesDependency, trace_context: TraceDependency
) -> ChatMessage:
    """Flow 4, step 1: validate match, persist message, and deliver online or queue offline push."""
    match = await validate_active_match(match_id, request.sender_id, resources, trace_context)
    recipient_id = match.user_id_2 if request.sender_id == match.user_id_1 else match.user_id_1
    message = await persist_chat_message(match_id, request, resources, trace_context)
    delivery_status = await route_message_to_recipient(message, recipient_id, resources, trace_context)
    return message.model_copy(update={"status": delivery_status})


@router.get("/matches/{match_id}/messages")
async def fetch_conversation_history(
    match_id: str, resources: ResourcesDependency, trace_context: TraceDependency, limit: int = 50
) -> list[ChatMessage]:
    """Flow 4, step 6: read chronological messages for a match after reconnecting."""
    messages = await resources.activity_store.list_messages(match_id, limit)
    trace_event(TraceEvent.READ, trace_context, f"messages ({match_id}: {len(messages)} rows)")
    return messages


async def validate_active_match(
    match_id: str, sender_id: str, resources: ServiceResources, trace_context: TraceContext
) -> MatchRecord:
    """Flow 4, step 2: verify sender belongs to an active match or reject with 403."""
    match = await resources.activity_store.get_active_match(match_id)
    trace_event(TraceEvent.READ, trace_context, f"matches ({match_id})")
    if match is None or sender_id not in (match.user_id_1, match.user_id_2):
        trace_event(TraceEvent.REJECT, trace_context, f"sender {sender_id} not matched in {match_id}")
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="users are not matched")
    return match


async def persist_chat_message(
    match_id: str, request: MessageRequest, resources: ServiceResources, trace_context: TraceContext
) -> ChatMessage:
    """Flow 4, step 3: write time-ordered message row partitioned by match_id."""
    message = await resources.activity_store.insert_message(match_id, request.sender_id, request.content)
    trace_event(TraceEvent.WRITE, trace_context, f"messages ({match_id}/{message.message_id[:12]})")
    return message


async def route_message_to_recipient(
    message: ChatMessage, recipient_id: str, resources: ServiceResources, trace_context: TraceContext
) -> MessageStatus:
    """Flow 4, step 4: route to recipient's WebSocket Gateway if online, else enqueue offline push."""
    gateway_id = await resources.realtime_broker.lookup_user_gateway(recipient_id)
    trace_event(TraceEvent.READ, trace_context, f"HGET online_users {recipient_id} -> {gateway_id or 'offline'}")
    event = RealtimeEvent(
        event_type="chat_message",
        target_user_id=recipient_id,
        match_id=message.match_id,
        sender_id=message.sender_id,
        detail=message.content,
    )
    if gateway_id is not None:
        channel = await resources.realtime_broker.publish_to_gateway(gateway_id, event, trace_context)
        trace_event(TraceEvent.PUBLISH, trace_context, f"{channel} (chat_message)")
        return MessageStatus.DELIVERED
    notify_url = f"{resources.settings.notification_service_url}/notifications"
    response = await traced_request(resources.http_client, "POST", notify_url, trace_context, json=event.model_dump())
    response.raise_for_status()
    return MessageStatus.SENT


app = create_service_app("messaging_service", router)
