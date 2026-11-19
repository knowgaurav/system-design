"""WebSocket Gateway: stateful client connections and real-time delivery (chapter sections 4.4, 6.3).

Gateway steps:
1. handle_client_connection register/unregister online_users and handle client WebSocket lifecycle
2. consume_gateway_channel  subscribe to ws:gateway:{instance_id} and deliver real-time events
3. deliver_event_to_socket  push match or chat JSON with trace fields over the local WebSocket
"""

from fastapi import APIRouter, WebSocket, WebSocketDisconnect

from design_tinder.models import RealtimeEvent
from design_tinder.tracing import TraceContext, TraceEvent, new_trace, trace_event
from design_tinder.wiring import ServiceResources, create_service_app

router = APIRouter()
active_sockets: dict[str, WebSocket] = {}


@router.websocket("/ws/{user_id}")
async def handle_client_connection(user_id: str, websocket: WebSocket) -> None:
    """Flow 3/4: register user in Redis online_users, keep socket open, and clean up on disconnect."""
    resources: ServiceResources = websocket.app.state.resources
    instance_id = resources.settings.instance_id
    connect_trace = new_trace(sampled=True)
    await websocket.accept()
    active_sockets[user_id] = websocket
    await resources.realtime_broker.register_online_user(user_id, instance_id)
    trace_event(TraceEvent.STATE, connect_trace, f"HSET online_users {user_id} -> gateway#{instance_id}")
    try:
        while True:
            await websocket.receive_text()
    except WebSocketDisconnect:
        pass
    finally:
        active_sockets.pop(user_id, None)
        await resources.realtime_broker.unregister_online_user(user_id)
        trace_event(TraceEvent.STATE, connect_trace, f"HDEL online_users {user_id}")


async def consume_gateway_channel(resources: ServiceResources) -> None:
    """Flow 3, step 7: listen on ws:gateway:{instance_id} and deliver events to local sockets."""
    instance_id = resources.settings.instance_id
    async for envelope in resources.realtime_broker.consume_gateway_messages(instance_id):
        trace_context = envelope.trace_context()
        event = envelope.payload
        trace_event(TraceEvent.CONSUME, trace_context, f"ws:gateway:{instance_id} ({event.event_type})")
        await deliver_event_to_socket(event, trace_context)


async def deliver_event_to_socket(event: RealtimeEvent, trace_context: TraceContext) -> None:
    """Push a real-time match or message payload with propagated trace fields to the local socket."""
    socket = active_sockets.get(event.target_user_id)
    if socket is None:
        trace_event(TraceEvent.DROP, trace_context, f"no local socket for {event.target_user_id}")
        return
    traced_payload = event.model_copy(
        update={"trace_id": trace_context.trace_id, "origin_ts_ns": trace_context.origin_ts_ns}
    )
    await socket.send_text(traced_payload.model_dump_json())
    trace_event(TraceEvent.DELIVER, trace_context, f"WS -> {event.target_user_id} ({event.event_type})")


app = create_service_app("websocket_gateway", router, background_task=consume_gateway_channel)
