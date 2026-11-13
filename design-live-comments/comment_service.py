"""Write API logic and the small amount of wiring needed to run the example.

HTTP success means the comment AND outbox row committed, not that every viewer
received it. A worker publishes later. This deliberately fixes the notes' unsafe
'202 + two fire-and-forget background tasks' interpretation.
"""

import math
import threading
from typing import Optional

from broker import Broker, BrokerUnavailable, RegionalRelay
from gateway import Gateway
from storage import CommentStore


class OutboxWorker:
    def __init__(self, store: CommentStore, central: Broker) -> None:
        self.store, self.central = store, central
        self._lock = threading.Lock()

    def flush(self) -> int:
        count = 0
        # One dispatcher preserves commit order in this teaching implementation.
        with self._lock:
            for comment in self.store.pending():
                self.central.publish("all-comments", comment)
                # Crash here? The outbox retries; viewers deduplicate by comment_id.
                self.store.mark_published(comment.comment_id)
                count += 1
        return count


class CommentService:
    def __init__(self, store: CommentStore) -> None:
        self.store = store

    def post(self, stream_id: str, user_id: str, username: str,
             text: str, client_message_id: str) -> dict:
        for label, value in (("user_id", user_id), ("username", username),
                             ("text", text), ("client_message_id", client_message_id)):
            if not isinstance(value, str) or not value.strip():
                raise ValueError(label + " must be a nonempty string")
        if len(text) > 500 or len(user_id) > 100 or len(username) > 100 or len(client_message_id) > 100:
            raise ValueError("text is limited to 500 characters; identifiers/names to 100")
        comment, created = self.store.append(stream_id, user_id, username, text, client_message_id)
        return {"status": "accepted", "created": created, "comment": comment.to_dict()}

    def playback(self, stream_id: str, start_time: float, duration: float,
                 limit: int = 20, pagination_token: Optional[int] = None) -> dict:
        self.store.stream_start(stream_id)
        if (not math.isfinite(start_time) or not math.isfinite(duration)
                or start_time < 0 or not 0 < duration <= 3600 or start_time + duration > 1e12):
            raise ValueError("start_time must be nonnegative; duration must be 0..3600 seconds")
        if not 1 <= limit <= 100 or (pagination_token is not None and pagination_token < 0):
            raise ValueError("limit must be 1..100 and pagination_token nonnegative")
        rows = self.store.read(
            stream_id, after=pagination_token or 0,
            start_ms=round(start_time * 1000), end_ms=round((start_time + duration) * 1000),
            limit=limit + 1,
        )
        more = len(rows) > limit
        page = rows[:limit]
        return {
            "comments": [comment.to_dict() for comment in page],
            "next_pagination_token": page[-1].comment_id if more else None,
            "next_start_time": None if more else start_time + duration,
        }


class LiveComments:
    """One-process playground: two regions, two US gateways, one EU gateway."""

    def __init__(self, database: str = ":memory:") -> None:
        self.store = CommentStore(database)
        self.central = Broker("central")
        self.regions = {name: Broker(name) for name in ("us", "eu")}
        self.relays = [RegionalRelay(self.central, broker) for broker in self.regions.values()]
        self.gateways = {
            name: Gateway(name, self.regions[region], self.store)
            for name, region in (("us-1", "us"), ("us-2", "us"), ("eu-1", "eu"))
        }
        self.service = CommentService(self.store)
        self.worker = OutboxWorker(self.store, self.central)
        self._stop = threading.Event()
        self._thread = None

    def start_worker(self) -> None:
        def run() -> None:
            while not self._stop.is_set():
                try:
                    self.worker.flush()
                except BrokerUnavailable:
                    pass  # Durable pending rows will be retried on the next tick.
                self._stop.wait(0.05)
        self._thread = threading.Thread(target=run, daemon=True)
        self._thread.start()

    def state(self) -> dict:
        return {
            "storage": self.store.inspect(),
            "central_subscriptions": self.central.subscriptions(),
            "regional_subscriptions": {name: broker.subscriptions() for name, broker in self.regions.items()},
            "gateways": {name: gateway.state() for name, gateway in self.gateways.items()},
        }

    def close(self) -> None:
        self._stop.set()
        if self._thread is not None:
            self._thread.join()
        for gateway in self.gateways.values():
            gateway.close()
        for relay in self.relays:
            relay.stop()
        self.store.close()
