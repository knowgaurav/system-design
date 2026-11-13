"""Identical-load comparisons through real, temporary gateway processes."""

import asyncio
import os
import random
import statistics
import sys
import time
from collections.abc import AsyncGenerator
from contextlib import AsyncExitStack, asynccontextmanager
from dataclasses import dataclass
from pathlib import Path
from uuid import uuid4

import httpx

from design_live_comments.client import ViewerStream, connect_viewer, post
from design_live_comments.models import DeliveryBatch, GatewayStats
from design_live_comments.tracing import TraceEvent, configure_tracing, trace_event


@dataclass(slots=True, frozen=True)
class Measurement:
    delivered: int
    frames: int
    median_ms: float
    p95_ms: float


@asynccontextmanager
async def temporary_gateway(
    port: int, label: str, batch_ms: int, broadcast: bool
) -> AsyncGenerator[int]:
    environment = dict(os.environ)
    environment.update(
        INSTANCE_ID=label,
        REGION="us",
        BATCH_WINDOW_MS=str(batch_ms),
        BROADCAST_TOPICS=str(broadcast).lower(),
        TRACE_SAMPLE_RATE="0",
    )
    with Path(f"logs/{label}.out").open("w") as output:
        process = await asyncio.create_subprocess_exec(
            sys.executable,
            "-m",
            "uvicorn",
            "design_live_comments.gateway.app:app",
            "--host",
            "127.0.0.1",
            "--port",
            str(port),
            "--log-level",
            "warning",
            "--no-access-log",
            env=environment,
            stdout=output,
            stderr=asyncio.subprocess.STDOUT,
        )
        try:
            async with httpx.AsyncClient(timeout=1) as http:
                async with asyncio.timeout(15):
                    while True:
                        if process.returncode is not None:
                            raise RuntimeError(f"Gateway failed; inspect logs/{label}.out")
                        try:
                            response = await http.get(f"http://127.0.0.1:{port}/health")
                            if response.status_code == 200:
                                break
                        except httpx.ConnectError:
                            pass
                        await asyncio.sleep(0.05)
            yield port
        finally:
            if process.returncode is None:
                process.terminate()
                try:
                    async with asyncio.timeout(5):
                        await process.wait()
                except TimeoutError:
                    process.kill()
                    await process.wait()


async def measure(viewer: ViewerStream, expected: int) -> Measurement:
    latencies: list[float] = []
    frames = 0
    async with asyncio.timeout(15):
        while len(latencies) < expected:
            frame = await viewer.next_frame()
            if frame.event != "comments":
                raise RuntimeError(f"Unexpected event: {frame.event}")
            received_at = time.time_ns()
            frames += 1
            for envelope in DeliveryBatch.model_validate_json(frame.body).comments:
                latencies.append((received_at - envelope.origin_ts_ns) / 1_000_000)
                trace_event(TraceEvent.CONSUME, envelope.trace_context(), "experiment received SSE")
    ordered = sorted(latencies)
    return Measurement(
        len(latencies),
        frames,
        statistics.median(latencies),
        ordered[min(len(ordered) - 1, int(len(ordered) * 0.95))],
    )


async def compare(mode: str) -> None:
    configure_tracing("experiment", mode)
    stream_id = mode + "-" + uuid4().hex[:8]
    generator = random.Random(42)
    payloads = [f"Comment {number}: {generator.randrange(1000)}" for number in range(12)]
    filtering = mode == "topic_filtering"
    async with httpx.AsyncClient(timeout=15) as http, AsyncExitStack() as stack:
        labels = ("broadcast", "targeted") if filtering else ("unbatched", "100ms-batch")
        ports = [
            await stack.enter_async_context(
                temporary_gateway(
                    8111 + condition,
                    f"exp-{mode}-{label}",
                    0 if filtering or condition == 0 else 100,
                    filtering and condition == 0,
                )
            )
            for condition, label in enumerate(labels)
        ]
        viewers = [
            await stack.enter_async_context(connect_viewer(http, port, stream_id, sampled=False))
            for port in ports
        ]
        async with asyncio.TaskGroup() as tasks:
            receivers = [tasks.create_task(measure(viewer, len(payloads))) for viewer in viewers]
            for text in payloads:
                await post(http, stream_id, text, sampled=False)
                if filtering:
                    await post(http, stream_id + "-other", text, sampled=False)
                await asyncio.sleep(0.002)
        await asyncio.sleep(0.15)
        print("Same seed=42, identical payloads and input schedule sent to both gateway processes.")
        print(
            f"{'mode':<15} {'received':>9} {'dropped':>8} {'delivered':>10} {'frames':>7} {'p50 ms':>9} {'p95 ms':>9}"
        )
        for label, port, receiver in zip(labels, ports, receivers, strict=True):
            response = await http.get(f"http://127.0.0.1:{port}/stats")
            stats = GatewayStats.model_validate_json(response.content)
            result = receiver.result()
            assert result.delivered == len(payloads)
            print(
                f"{label:<15} {stats.received:>9} {stats.dropped:>8} {result.delivered:>10} "
                f"{result.frames:>7} {result.median_ms:>9.1f} {result.p95_ms:>9.1f}"
            )
