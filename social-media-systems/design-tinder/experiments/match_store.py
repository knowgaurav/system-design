"""Experiment 2 (section 6.2): Approach 1 synchronous DB check vs Approach 2 Redis-based match detection."""

import argparse
import asyncio
import random
import statistics
import time
from dataclasses import dataclass

import httpx

from design_tinder.settings import Settings
from design_tinder.tracing import configure_tracing, new_trace, traced_request


@dataclass(slots=True, frozen=True)
class StoreResult:
    approach: str
    swipes: int
    matches: int
    avg_ms: float
    p95_ms: float
    throughput_qps: float


def build_workload(swipe_count: int, seed: int, prefix: str) -> list[tuple[str, str, str]]:
    """Build a deterministic sequence of swipes with both one-way and reciprocal likes."""
    rng = random.Random(seed)
    workload: list[tuple[str, str, str]] = []
    pair_count = swipe_count // 2
    for index in range(pair_count):
        user_a = f"{prefix}_a{index}"
        user_b = f"{prefix}_b{index}"
        action_a = "like" if rng.random() < 0.6 else "pass"
        action_b = "like" if rng.random() < 0.35 else "pass"
        workload.append((user_a, user_b, action_a))
        workload.append((user_b, user_a, action_b))
    return workload


async def send_swipe_timed(
    http_client: httpx.AsyncClient, url: str, user_a: str, user_b: str, action: str, match_mode: str
) -> tuple[bool, float]:
    """Execute one swipe request and measure wall latency in ms."""
    started_ns = time.perf_counter_ns()
    payload = {"user_id": user_a, "target_user_id": user_b, "action": action, "match_mode": match_mode}
    response = await traced_request(http_client, "POST", url, new_trace(sampled=False), json=payload)
    response.raise_for_status()
    return bool(response.json()["is_match"]), (time.perf_counter_ns() - started_ns) / 1_000_000


async def benchmark_approach(url: str, label: str, match_mode: str, swipe_count: int, seed: int) -> StoreResult:
    """Replay the identical swipe workload against one match detection approach."""
    workload = build_workload(swipe_count, seed, f"store_{match_mode}_{seed}")
    matches = 0
    latencies: list[float] = []
    wall_start_ns = time.perf_counter_ns()
    async with httpx.AsyncClient(timeout=15.0) as http_client:
        for user_a, user_b, action in workload:
            is_match, elapsed_ms = await send_swipe_timed(http_client, url, user_a, user_b, action, match_mode)
            matches += int(is_match)
            latencies.append(elapsed_ms)
    total_sec = max(0.001, (time.perf_counter_ns() - wall_start_ns) / 1_000_000_000)
    sorted_lat = sorted(latencies)
    p95 = sorted_lat[min(len(sorted_lat) - 1, int(len(sorted_lat) * 0.95))]
    return StoreResult(label, swipe_count, matches, statistics.mean(sorted_lat), p95, swipe_count / total_sec)


def print_table(results: list[StoreResult]) -> None:
    """Print side-by-side comparison of DB check vs Redis match detection."""
    header = f"{'approach':<16} {'swipes':>7} {'matches':>8} {'avg_ms':>9} {'p95_ms':>9} {'qps':>9}"
    print("\n=== Experiment 2: Synchronous DB Check vs Redis Match Detection (Section 6.2) ===")
    print(header)
    print("-" * len(header))
    for row in results:
        print(
            f"{row.approach:<16} {row.swipes:>7} {row.matches:>8} "
            f"{row.avg_ms:>9.2f} {row.p95_ms:>9.2f} {row.throughput_qps:>9.1f}"
        )


async def main() -> None:
    parser = argparse.ArgumentParser(description="Compare synchronous DB reverse-like check vs Redis match detection.")
    parser.add_argument("--swipes", type=int, default=160)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--mode", choices=("both", "db", "atomic"), default="both")
    args = parser.parse_args()
    configure_tracing("experiment", "match-store")
    url = f"{Settings().swipe_service_url}/swipes"
    runs = [("db_check", "db"), ("redis_atomic", "atomic")]
    if args.mode != "both":
        runs = [(label, mode) for label, mode in runs if mode == args.mode]
    results = [await benchmark_approach(url, label, mode, args.swipes, args.seed) for label, mode in runs]
    print_table(results)


if __name__ == "__main__":
    asyncio.run(main())
