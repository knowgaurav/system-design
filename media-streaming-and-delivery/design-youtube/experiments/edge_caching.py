"""Compare actual origin requests and response latency with and without an edge cache."""

import argparse
import asyncio
import math
import random
import statistics
import time

import httpx

from clients.player import download_manifest, download_video_segment
from clients.upload import upload_video
from design_youtube.models import ContentObject, StreamingManifest
from design_youtube.tracing import TraceContext, configure_tracing, new_trace
from experiments.common import print_table, selected_arms


async def measure_requests(
    client: httpx.AsyncClient, manifest: StreamingManifest, trace: TraceContext, enabled: bool, order: list[int]
) -> list[str]:
    origin_reads = 0
    origin_bytes = 0
    latencies: list[float] = []
    for number in order:
        path = manifest.renditions[0].segment_urls[number]
        started = time.perf_counter_ns()
        response = await download_video_segment(client, f"http://127.0.0.1:8500/{path}", trace, cache=enabled)
        latencies.append((time.perf_counter_ns() - started) / 1e6)
        if response.headers["x-cache"] == "MISS":
            origin_reads += 1
            origin_bytes += len(ContentObject.model_validate_json(response.content).content)
    hit_ratio = 1 - origin_reads / len(order)
    percentile = sorted(latencies)[math.ceil(0.95 * len(latencies)) - 1]
    return [
        str(origin_reads),
        str(origin_bytes),
        f"{hit_ratio:.1%}",
        f"{statistics.median(latencies):.2f}",
        f"{percentile:.2f}",
    ]


async def main(mode: str, requests: int, seed: int) -> None:
    configure_tracing("experiment", "edge_caching")
    weights = [1 / (number + 1) ** 1.3 for number in range(8)]
    order = random.Random(seed).choices(range(8), weights=weights, k=requests)
    rows: list[list[str]] = []
    async with httpx.AsyncClient(timeout=30) as client:
        for strategy in selected_arms(mode, ["disabled", "enabled"]):
            video = await upload_video(client, "Edge popularity system design", new_trace())
            trace = new_trace()
            manifest = await download_manifest(client, video, trace)
            metrics = await measure_requests(client, manifest, trace, strategy == "enabled", order)
            rows.append([strategy, *metrics])
    print_table(["cache", "origin GETs", "origin media bytes", "hit ratio", "p50 ms", "p95 ms"], rows)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mode", choices=["both", "disabled", "enabled"], default="both")
    parser.add_argument("--requests", type=int, default=500)
    parser.add_argument("--seed", type=int, default=42)
    arguments = parser.parse_args()
    if arguments.requests < 1:
        parser.error("--requests must be positive")
    asyncio.run(main(arguments.mode, arguments.requests, arguments.seed))
