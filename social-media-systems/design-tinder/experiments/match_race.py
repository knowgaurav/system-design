"""Experiment 1 (sections 4.3, 6.2): atomic Redis Lua match detection vs non-atomic check-then-write race."""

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
class RaceResult:
    mode: str
    pairs: int
    exact_matches: int
    missed_matches: int
    duplicates: int
    p50_ms: float
    p95_ms: float


async def send_like(
    http_client: httpx.AsyncClient, url: str, user_id: str, target_id: str, match_mode: str
) -> tuple[bool, float]:
    """Send one right swipe and return (is_match, latency_ms)."""
    trace_context = new_trace(sampled=False)
    started_ns = time.perf_counter_ns()
    payload = {"user_id": user_id, "target_user_id": target_id, "action": "like", "match_mode": match_mode}
    response = await traced_request(http_client, "POST", url, trace_context, json=payload)
    response.raise_for_status()
    elapsed_ms = (time.perf_counter_ns() - started_ns) / 1_000_000
    return bool(response.json()["is_match"]), elapsed_ms


async def fire_mutual_pair(
    http_client: httpx.AsyncClient, url: str, user_a: str, user_b: str, match_mode: str
) -> tuple[int, list[float]]:
    """Fire A->B and B->A right swipes simultaneously and return (matches_detected, latencies)."""
    async with asyncio.TaskGroup() as group:
        task_a = group.create_task(send_like(http_client, url, user_a, user_b, match_mode))
        task_b = group.create_task(send_like(http_client, url, user_b, user_a, match_mode))
    matched_a, latency_a = task_a.result()
    matched_b, latency_b = task_b.result()
    return int(matched_a) + int(matched_b), [latency_a, latency_b]


async def benchmark_mode(url: str, mode: str, pair_count: int, seed: int) -> RaceResult:
    """Run pair_count concurrent mutual-like pairs under one match detection mode."""
    rng = random.Random(seed)
    run_tag = f"{mode}_{rng.randint(1000, 9999)}"
    pairs = [(f"race_{run_tag}_a_{index}", f"race_{run_tag}_b_{index}") for index in range(pair_count)]
    exact = 0
    missed = 0
    duplicates = 0
    latencies: list[float] = []
    async with httpx.AsyncClient(timeout=15.0) as http_client:
        for user_a, user_b in pairs:
            match_count, pair_latencies = await fire_mutual_pair(http_client, url, user_a, user_b, mode)
            latencies.extend(pair_latencies)
            exact += int(match_count == 1)
            missed += int(match_count == 0)
            duplicates += int(match_count > 1)
    sorted_lat = sorted(latencies)
    p95_idx = min(len(sorted_lat) - 1, int(len(sorted_lat) * 0.95))
    return RaceResult(mode, pair_count, exact, missed, duplicates, statistics.median(sorted_lat), sorted_lat[p95_idx])


def print_table(results: list[RaceResult]) -> None:
    """Print before/after comparison table for naive vs atomic match detection."""
    header = f"{'mode':<10} {'pairs':>6} {'exact':>7} {'missed':>8} {'dups':>6} {'p50_ms':>9} {'p95_ms':>9}"
    print("\n=== Experiment 1: Concurrent Mutual-Like Race (Section 4.3 & 6.2) ===")
    print(header)
    print("-" * len(header))
    for row in results:
        print(
            f"{row.mode:<10} {row.pairs:>6} {row.exact_matches:>7} {row.missed_matches:>8} "
            f"{row.duplicates:>6} {row.p50_ms:>9.2f} {row.p95_ms:>9.2f}"
        )


async def main() -> None:
    parser = argparse.ArgumentParser(description="Compare naive vs atomic Lua match detection under concurrent swipes.")
    parser.add_argument("--pairs", type=int, default=40)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--mode", choices=("both", "naive", "atomic"), default="both")
    args = parser.parse_args()
    configure_tracing("experiment", "match-race")
    url = f"{Settings().swipe_service_url}/swipes"
    modes = ["naive", "atomic"] if args.mode == "both" else [args.mode]
    results = [await benchmark_mode(url, mode, args.pairs, args.seed) for mode in modes]
    print_table(results)


if __name__ == "__main__":
    asyncio.run(main())
