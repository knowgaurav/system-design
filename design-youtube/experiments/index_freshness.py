"""Restart the dedicated stack with two indexing delays and measure identical search polls."""

import argparse
import asyncio
import os
import time
from pathlib import Path

import httpx

from clients.search import search_videos
from clients.upload import upload_video
from design_youtube.tracing import TraceContext, configure_tracing, load_records, new_trace
from experiments.common import print_table


async def run_make(target: str, delay: float) -> None:
    environment = os.environ.copy()
    environment["INDEX_DELAY"] = str(delay)
    await asyncio.to_thread(Path("logs").mkdir, exist_ok=True)
    with await asyncio.to_thread(Path("logs/indexing-lifecycle.txt").open, "a") as output:
        process = await asyncio.create_subprocess_exec(
            "make", target, env=environment, stdout=output, stderr=asyncio.subprocess.STDOUT
        )
        return_code = await process.wait()
    if return_code != 0:
        raise RuntimeError("Lifecycle command failed; inspect logs/indexing-lifecycle.txt")


async def live_timestamp(trace: TraceContext) -> int:
    records = await asyncio.to_thread(load_records, Path("logs"))
    for record in records:
        if record.trace_id == trace.trace_id and record.service == "metadata" and record.detail.endswith("status=live"):
            return record.ts_ns
    raise AssertionError("No live metadata write found in trace")


async def run_arm(delay: float, polls: int, interval: float) -> list[str]:
    await run_make("down", delay)
    await run_make("up-bg", delay)
    configure_tracing("experiment", "index_freshness")
    trace = new_trace()
    visible_ts_ns: int | None = None
    misses = 0
    async with httpx.AsyncClient(timeout=30) as client:
        video = await upload_video(client, "Freshness experiment fixed workload", trace)
        for _ in range(polls):
            results = await search_videos(client, "Freshness experiment fixed workload", trace)
            matched = video.video_id in [result.video_id for result in results]
            if matched and visible_ts_ns is None:
                visible_ts_ns = time.time_ns()
            if not matched:
                misses += 1
            await asyncio.sleep(interval)
    assert visible_ts_ns is not None, "Increase --polls to cover the configured indexing delay"
    lag_ms = (visible_ts_ns - await live_timestamp(trace)) / 1e6
    return [f"{delay:.2f}", str(polls), str(misses), f"{lag_ms:.2f}"]


async def main(delays: list[float], polls: int, interval: float) -> None:
    rows: list[list[str]] = []
    for delay in delays:
        rows.append(await run_arm(delay, polls, interval))
    print_table(["index delay s", "search polls", "temporary misses", "live -> searchable ms"], rows)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--delays", type=float, nargs=2, default=[0.05, 0.5])
    parser.add_argument("--polls", type=int, default=60)
    parser.add_argument("--interval", type=float, default=0.02)
    arguments = parser.parse_args()
    if min(arguments.delays) < 0 or arguments.polls < 1 or arguments.interval < 0:
        parser.error("delays/interval must be nonnegative and polls positive")
    asyncio.run(main(arguments.delays, arguments.polls, arguments.interval))
