"""Stateful SSE gateway: shared topic subscriptions, bounded queues, and batching.

No sockets here: server.py is just the HTTP adapter. A real gateway runs an async
network stack, but follows this same subscribe -> catch up -> deliver lifecycle.
"""

import json
import threading
import time
from collections import deque
from typing import Dict, List, Optional

from broker import Broker
from models import Comment
from storage import CommentStore


class ConnectionClosed(RuntimeError):
    pass


class Viewer:
    def __init__(self, store: CommentStore, stream_id: str, queue_size: int) -> None:
        self.store, self.stream_id = store, stream_id
        self.cursor = 0
        self.replay_through = 0
        self.queue_size = queue_size
        self.closed_reason = ""
        self._pending = deque()
        self._condition = threading.Condition()

    def enqueue(self, comment: Comment) -> None:
        with self._condition:
            if self.closed_reason:
                return
            if len(self._pending) >= self.queue_size:
                # Never let one slow socket stall the broker or other viewers.
                self.closed_reason = "slow_consumer: reconnect using Last-Event-ID"
            else:
                self._pending.append(comment)
            self._condition.notify_all()

    def close(self, reason: str = "disconnected") -> None:
        with self._condition:
            self.closed_reason = reason
            self._condition.notify_all()

    def next_batch(self, timeout: float = 15, batch_window: float = 0.1,
                   max_batch: int = 20) -> List[Comment]:
        if self.closed_reason:
            raise ConnectionClosed(self.closed_reason)
        if self.cursor < self.replay_through:
            page = self.store.read(self.stream_id, self.cursor, self.replay_through, limit=max_batch)
            if page:
                self.cursor = page[-1].comment_id
                return page
            self.cursor = self.replay_through

        deadline = time.monotonic() + timeout
        with self._condition:
            while not self._pending and not self.closed_reason:
                remaining = deadline - time.monotonic()
                if remaining <= 0:
                    return []  # HTTP adapter sends a heartbeat, not an empty comment event.
                self._condition.wait(remaining)
            batch_deadline = min(deadline, time.monotonic() + batch_window)
            while len(self._pending) < max_batch and not self.closed_reason:
                remaining = batch_deadline - time.monotonic()
                if remaining <= 0:
                    break
                self._condition.wait(remaining)
            if self.closed_reason:
                raise ConnectionClosed(self.closed_reason)
            # Retries after publish-before-ack can deliver the same comment again.
            unique = {}
            for _ in range(min(max_batch, len(self._pending))):
                comment = self._pending.popleft()
                if comment.comment_id > self.cursor:
                    unique[comment.comment_id] = comment
        batch = sorted(unique.values(), key=lambda comment: comment.comment_id)
        if batch:
            self.cursor = batch[-1].comment_id
        return batch


def sse_frame(batch: List[Comment]) -> str:
    if not batch:
        return ": heartbeat\n\n"
    event = "new_comment" if len(batch) == 1 else "comments"
    data = batch[0].to_dict() if len(batch) == 1 else {"comments": [c.to_dict() for c in batch]}
    return "id: {}\nevent: {}\ndata: {}\n\n".format(
        batch[-1].comment_id, event, json.dumps(data, ensure_ascii=False)
    )


class Gateway:
    def __init__(self, name: str, broker: Broker, store: CommentStore,
                 queue_size: int = 256) -> None:
        self.name, self.broker, self.store = name, broker, store
        self.queue_size = queue_size
        self._viewers: Dict[str, List[Viewer]] = {}
        self._unsubscribe = {}
        self._lock = threading.RLock()

    def connect(self, stream_id: str, after: Optional[int] = None) -> Viewer:
        self.store.stream_start(stream_id)
        if after is not None and after < 0:
            raise ValueError("cursor cannot be negative")
        viewer = Viewer(self.store, stream_id, self.queue_size)
        with self._lock:
            viewers = self._viewers.setdefault(stream_id, [])
            viewers.append(viewer)
            if len(viewers) == 1:
                self._unsubscribe[stream_id] = self.broker.subscribe(
                    "comments:" + stream_id, lambda comment: self._fanout(stream_id, comment)
                )
            # Subscribe FIRST, then read the durable high-water mark. Comments arriving
            # during replay are buffered; overlap is deduplicated by comment_id.
            high_water = self.store.latest_id(stream_id)
            if after is not None and after > high_water:
                self.disconnect(viewer)
                raise ValueError("cursor is ahead of this stream")
            viewer.cursor = high_water if after is None else after
            viewer.replay_through = high_water
        return viewer

    def _fanout(self, stream_id: str, comment: Comment) -> None:
        with self._lock:
            viewers = list(self._viewers.get(stream_id, []))
        for viewer in viewers:
            viewer.enqueue(comment)

    def disconnect(self, viewer: Viewer) -> None:
        with self._lock:
            viewers = self._viewers.get(viewer.stream_id, [])
            if viewer in viewers:
                viewers.remove(viewer)
            viewer.close()
            if not viewers and viewer.stream_id in self._viewers:
                self._unsubscribe.pop(viewer.stream_id)()
                del self._viewers[viewer.stream_id]

    def state(self) -> dict:
        with self._lock:
            return {stream: len(viewers) for stream, viewers in self._viewers.items()}

    def close(self) -> None:
        with self._lock:
            for viewers in list(self._viewers.values()):
                for viewer in list(viewers):
                    self.disconnect(viewer)
