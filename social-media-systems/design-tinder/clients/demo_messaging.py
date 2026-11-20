"""Flow 4 demo: online cross-gateway chat, offline push fallback + reconnect catch-up, and non-match rejection."""

import asyncio
import json

import httpx
import websockets

from design_tinder.settings import Settings
from design_tinder.tracing import TraceContext, configure_tracing, new_trace, print_trace, traced_request


async def create_match(http_client: httpx.AsyncClient, swipe_url: str, user_a: str, user_b: str) -> str:
    """Create a mutual match between user_a and user_b and return match_id."""
    setup_trace = new_trace(sampled=False)
    await traced_request(
        http_client,
        "POST",
        swipe_url,
        setup_trace,
        json={"user_id": user_a, "target_user_id": user_b, "action": "like"},
    )
    resp = await traced_request(
        http_client,
        "POST",
        swipe_url,
        setup_trace,
        json={"user_id": user_b, "target_user_id": user_a, "action": "like"},
    )
    resp.raise_for_status()
    return str(resp.json()["match"]["match_id"])


async def exchange_online_message(match_id: str, online_trace: TraceContext) -> str:
    """Send a chat frame from gateway#1 to gateway#2 and return the delivered message text."""
    frame = json.dumps(
        {
            "match_id": match_id,
            "content": "Hey! Any favorite trails?",
            "trace_id": online_trace.trace_id,
            "origin_ts_ns": online_trace.origin_ts_ns,
        }
    )
    async with (
        websockets.connect("ws://127.0.0.1:8501/ws/u_chat_a") as alex_ws,
        websockets.connect("ws://127.0.0.1:8502/ws/u_chat_b") as jordan_ws,
    ):
        await asyncio.sleep(0.15)
        await alex_ws.send(frame)
        async with asyncio.timeout(3.0):
            return str(json.loads(str(await jordan_ws.recv()))["detail"])


def print_messaging_summary(
    delivered: str,
    offline_status: str,
    history_count: int,
    reject_code: int,
    online: TraceContext,
    offline: TraceContext,
    reject: TraceContext,
) -> None:
    """Print delivery outcomes and all three Flow 4 traces."""
    print(f"\nOnline WS delivered to u_chat_b: {delivered}")
    print(f"Offline send status: {offline_status} | Catch-up count: {history_count} | Stranger HTTP: {reject_code}")
    print("\n--- Flow 4a Trace (Online Cross-Gateway Chat: gateway#1 -> Messaging -> Pub/Sub -> gateway#2) ---")
    print_trace(online.trace_id)
    print("\n--- Flow 4b Trace (Offline Recipient: Messaging -> Notification Push Queue -> History Catch-Up) ---")
    print_trace(offline.trace_id)
    print("\n--- Flow 4c Trace (Unmatched Sender Rejected with 403) ---")
    print_trace(reject.trace_id)


async def run_offline_and_reject_checks(
    http_client: httpx.AsyncClient, msg_url: str, offline_trace: TraceContext, reject_trace: TraceContext
) -> tuple[str, int, int]:
    """Send to an offline user, fetch conversation history, and test non-match rejection."""
    offline_resp = await traced_request(
        http_client, "POST", msg_url, offline_trace, json={"sender_id": "u_chat_a", "content": "See you Saturday!"}
    )
    history_resp = await traced_request(http_client, "GET", msg_url, offline_trace)
    reject_resp = await traced_request(
        http_client, "POST", msg_url, reject_trace, json={"sender_id": "u_stranger", "content": "Spam!"}
    )
    return str(offline_resp.json()["status"]), len(history_resp.json()), reject_resp.status_code


async def run_messaging_demo() -> None:
    """Exercise online WS chat, offline push fallback + history fetch, and 403 rejection."""
    settings = Settings()
    configure_tracing("client", "demo-messaging")
    online_trace = new_trace(sampled=True)
    offline_trace = new_trace(sampled=True)
    reject_trace = new_trace(sampled=True)
    async with httpx.AsyncClient(timeout=10.0) as http_client:
        match_id = await create_match(http_client, f"{settings.swipe_service_url}/swipes", "u_chat_a", "u_chat_b")
        delivered = await exchange_online_message(match_id, online_trace)
        await asyncio.sleep(0.15)
        msg_url = f"{settings.messaging_service_url}/matches/{match_id}/messages"
        offline_status, history_count, reject_code = await run_offline_and_reject_checks(
            http_client, msg_url, offline_trace, reject_trace
        )
    print_messaging_summary(
        delivered, offline_status, history_count, reject_code, online_trace, offline_trace, reject_trace
    )


if __name__ == "__main__":
    asyncio.run(run_messaging_demo())
