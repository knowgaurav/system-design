"""Flow 3 demo: atomic Redis match detection + cross-gateway WebSocket delivery + offline push queue."""

import asyncio
import json

import httpx
import websockets

from design_tinder.settings import Settings
from design_tinder.tracing import TraceContext, configure_tracing, new_trace, print_trace, traced_request


async def post_swipe(
    http_client: httpx.AsyncClient, swipe_url: str, user_id: str, target_user_id: str, trace_context: TraceContext
) -> None:
    """Send one right-swipe request and assert HTTP 201."""
    payload = {"user_id": user_id, "target_user_id": target_user_id, "action": "like"}
    response = await traced_request(http_client, "POST", swipe_url, trace_context, json=payload)
    response.raise_for_status()


async def recv_json(socket: websockets.ClientConnection) -> dict[str, str]:
    """Read one JSON WebSocket event within a bounded timeout."""
    async with asyncio.timeout(3.0):
        return json.loads(str(await socket.recv()))


def print_matching_traces(
    first_trace: TraceContext,
    match_trace: TraceContext,
    offline_trace: TraceContext,
    alex_detail: str,
    jordan_detail: str,
) -> None:
    """Print delivered WebSocket banners and all three Flow 3 traces."""
    print(f"\nAlex WS received:   {alex_detail}")
    print(f"Jordan WS received: {jordan_detail}")
    print("\n--- Flow 3a Trace (First Right Swipe: Pending Like Stored in Redis) ---")
    print_trace(first_trace.trace_id)
    print("\n--- Flow 3b Trace (Reciprocal Right Swipe: Atomic Match + Cross-Gateway WS Delivery) ---")
    print_trace(match_trace.trace_id)
    print("\n--- Flow 3c Trace (Match with Offline User: WS for Alex + Push Queue for Sam) ---")
    print_trace(offline_trace.trace_id)


async def run_matching_demo() -> None:
    """Connect Alex (gateway#1) and Jordan (gateway#2), swipe mutually, and also match an offline user."""
    settings = Settings()
    configure_tracing("client", "demo-matching")
    first_trace = new_trace(sampled=True)
    match_trace = new_trace(sampled=True)
    offline_trace = new_trace(sampled=True)
    swipe_url = f"{settings.swipe_service_url}/swipes"

    async with (
        websockets.connect("ws://127.0.0.1:8501/ws/u_alex") as alex_ws,
        websockets.connect("ws://127.0.0.1:8502/ws/u_jordan") as jordan_ws,
        httpx.AsyncClient(timeout=10.0) as http_client,
    ):
        await asyncio.sleep(0.15)
        await post_swipe(http_client, swipe_url, "u_alex", "u_jordan", first_trace)
        await post_swipe(http_client, swipe_url, "u_jordan", "u_alex", match_trace)
        alex_msg = await recv_json(alex_ws)
        jordan_msg = await recv_json(jordan_ws)
        await post_swipe(http_client, swipe_url, "u_sam_offline", "u_alex", new_trace(sampled=False))
        await post_swipe(http_client, swipe_url, "u_alex", "u_sam_offline", offline_trace)
        await recv_json(alex_ws)

    print_matching_traces(first_trace, match_trace, offline_trace, alex_msg["detail"], jordan_msg["detail"])


if __name__ == "__main__":
    asyncio.run(run_matching_demo())
