"""
Topic 4: Group fan-out (hybrid strategy).

    members <  direct_threshold -> sender's chat server fans out directly   (lowest latency, most groups)
    members >= direct_threshold -> split into chunks, put on a queue, a worker pool fans out
                                   (no single server bottleneck; survives a worker crash)

Either way recipients are batched BY CHAT SERVER (see DeliveryDispatcher), and the message was
already persisted + written to every member's inbox, so offline members get it on reconnect.

Real infra:
    - Membership : PostgreSQL group_members(group_id, user_id) PRIMARY KEY (group_id, user_id),
                   cached as Redis SET group:{group_id}:members (invalidate on join/leave).
    - Queue      : Kafka topic 'group-fanout', record key = group_id (keeps per-group order on one
                   partition); workers form a consumer group, autoscaled on consumer lag (e.g. KEDA).
    - Semantics  : commit the offset only AFTER dispatch -> at-least-once; duplicates are harmless
                   because clients dedupe by message_id. Failed chunks -> retry topic -> DLQ.
    - Cost knob  : direct_threshold and chunk_size are tuned from load tests, not fixed numbers.
"""

from __future__ import annotations

import asyncio
import logging
from collections.abc import Sequence
from dataclasses import dataclass
from types import TracebackType
from typing import Self

from chat_server import DeliveryDispatcher
from models import Message

logger = logging.getLogger(__name__)


class GroupDirectory:
    def __init__(self) -> None:
        self._members_by_group: dict[str, list[str]] = {}

    def create_group(self, group_id: str, member_ids: Sequence[str], max_members: int = 500) -> None:
        unique_member_ids = list(dict.fromkeys(member_ids))
        if len(unique_member_ids) > max_members:
            raise ValueError(f"group {group_id} exceeds the {max_members}-member cap")
        self._members_by_group[group_id] = unique_member_ids

    def members_of(self, group_id: str) -> list[str]:
        if group_id not in self._members_by_group:
            raise KeyError(f"unknown group {group_id}")
        return list(self._members_by_group[group_id])


@dataclass(frozen=True, slots=True)
class FanoutTask:
    message: Message
    recipient_ids: tuple[str, ...]


class HybridFanoutRouter:
    """Use as `async with HybridFanoutRouter(...) as router:` so workers start and stop cleanly."""

    def __init__(
        self,
        dispatcher: DeliveryDispatcher,
        direct_threshold: int = 100,
        chunk_size: int = 50,
        worker_count: int = 3,
    ) -> None:
        if direct_threshold < 1 or chunk_size < 1 or worker_count < 1:
            raise ValueError("direct_threshold, chunk_size and worker_count must be >= 1")
        self._dispatcher = dispatcher
        self._direct_threshold = direct_threshold
        self._chunk_size = chunk_size
        self._worker_count = worker_count
        self._queue: asyncio.Queue[FanoutTask] = asyncio.Queue()
        self._workers: list[asyncio.Task[None]] = []
        self.direct_fanout_count = 0
        self.queued_chunk_count = 0

    async def __aenter__(self) -> Self:
        self._workers = [
            asyncio.create_task(self._worker_loop(f"fanout-worker-{index}"), name=f"fanout-worker-{index}")
            for index in range(self._worker_count)
        ]
        return self

    async def __aexit__(
        self,
        exception_type: type[BaseException] | None,
        exception: BaseException | None,
        traceback: TracebackType | None,
    ) -> None:
        for worker in self._workers:
            worker.cancel()
        await asyncio.gather(*self._workers, return_exceptions=True)
        self._workers.clear()

    async def route(self, message: Message, recipient_ids: Sequence[str]) -> None:
        if len(recipient_ids) < self._direct_threshold:
            self.direct_fanout_count += 1
            report = await self._dispatcher.dispatch(message, recipient_ids)
            logger.info(
                "FANOUT direct: %d members over %d servers", len(recipient_ids), report.server_batches
            )
            return

        for start_index in range(0, len(recipient_ids), self._chunk_size):
            chunk = tuple(recipient_ids[start_index:start_index + self._chunk_size])
            self._queue.put_nowait(FanoutTask(message, chunk))
            self.queued_chunk_count += 1
        logger.info(
            "FANOUT queued: %d members -> %d chunks of <=%d",
            len(recipient_ids),
            -(-len(recipient_ids) // self._chunk_size),
            self._chunk_size,
        )

    async def drain(self) -> None:
        await self._queue.join()

    async def _worker_loop(self, worker_name: str) -> None:
        while True:
            task = await self._queue.get()
            try:
                report = await self._dispatcher.dispatch(task.message, task.recipient_ids)
                logger.info(
                    "%s delivered chunk of %d over %d servers (%d offline)",
                    worker_name,
                    len(task.recipient_ids),
                    report.server_batches,
                    len(report.offline_user_ids),
                )
            except Exception:
                logger.exception("%s failed a chunk; real system: retry topic -> DLQ", worker_name)
            finally:
                self._queue.task_done()
