"""Notification Service: Flow 3 step 6 & Flow 4 offline fallback (chapter sections 4.3, 6.3).

Notification steps:
1. receive_notification      accept an event to deliver to a target user
2. deliver_user_notification check online_users in Redis -> publish to gateway or enqueue push
"""

from fastapi import APIRouter

from design_tinder.models import NotificationResult, RealtimeEvent
from design_tinder.tracing import TraceContext, TraceEvent, trace_event
from design_tinder.wiring import ResourcesDependency, ServiceResources, TraceDependency, create_service_app

router = APIRouter()


@router.post("/notifications")
async def receive_notification(
    event: RealtimeEvent, resources: ResourcesDependency, trace_context: TraceDependency
) -> NotificationResult:
    """Flow 3, step 6: accept a match or message notification and route it by online status."""
    channel = await deliver_user_notification(event, resources, trace_context)
    return NotificationResult(target_user_id=event.target_user_id, channel=channel)


async def deliver_user_notification(
    event: RealtimeEvent, resources: ServiceResources, trace_context: TraceContext
) -> str:
    """Route via WebSocket Gateway Pub/Sub when online, else enqueue offline push notification."""
    gateway_id = await resources.realtime_broker.lookup_user_gateway(event.target_user_id)
    trace_event(
        TraceEvent.READ, trace_context, f"HGET online_users {event.target_user_id} -> {gateway_id or 'offline'}"
    )
    if gateway_id is not None:
        channel = await resources.realtime_broker.publish_to_gateway(gateway_id, event, trace_context)
        trace_event(TraceEvent.PUBLISH, trace_context, f"{channel} ({event.event_type})")
        return channel
    queue_key = await resources.realtime_broker.enqueue_push_notification(event, trace_context)
    trace_event(TraceEvent.ENQUEUE, trace_context, f"{queue_key} ({event.event_type})")
    trace_event(TraceEvent.DELIVER, trace_context, f"simulated APNs/FCM push -> {event.target_user_id}")
    return queue_key


app = create_service_app("notification_service", router)
