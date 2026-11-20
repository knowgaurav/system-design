"""Experiment 3 (sections 4.2, 6.1, 6.4): cold vs warm profile and recommendation caching."""

import argparse
import asyncio
import random
import statistics
import time
from dataclasses import dataclass
from pathlib import Path

import httpx

from design_tinder.settings import Settings
from design_tinder.tracing import configure_tracing, load_records, new_trace, traced_request


@dataclass(slots=True, frozen=True)
class CacheResult:
    cache_mode: str
    queries: int
    avg_ms: float
    p95_ms: float
    db_batch_reads: int
    rec_cache_hits: int
    profile_cache_hits: int


async def seed_spatial_users(http_client: httpx.AsyncClient, base_url: str, user_count: int, seed: int) -> list[str]:
    """Seed user_count SF-area profiles with deterministic coordinates and preferences."""
    rng = random.Random(seed)
    user_ids: list[str] = []
    for index in range(user_count):
        user_id = f"exp_geo_{seed}_{index:03d}"
        gender = "female" if index % 2 == 0 else "male"
        wanted = "male" if gender == "female" else "female"
        payload = {
            "name": f"User{index}",
            "bio": f"Bay Area hiker #{index}",
            "photos": [f"https://cdn.datingapp.com/{user_id}/1.jpg"],
            "birth_date": f"{rng.randint(1992, 2000)}-06-15",
            "gender": gender,
            "latitude": 37.7749 + rng.uniform(-0.18, 0.18),
            "longitude": -122.4194 + rng.uniform(-0.18, 0.18),
            "preferences": {"age_range": {"min": 22, "max": 38}, "gender_preference": [wanted], "max_distance_km": 30},
        }
        response = await traced_request(
            http_client, "PUT", f"{base_url}/users/{user_id}/profile", new_trace(sampled=False), json=payload
        )
        response.raise_for_status()
        user_ids.append(user_id)
    return user_ids


def count_trace_metrics(trace_ids: set[str]) -> tuple[int, int, int]:
    """Count DB batch profile reads, rec cache hits, and profile cache hits from trace JSONL logs."""
    records = load_records(Path("logs"))
    db_reads = 0
    rec_hits = 0
    profile_hits = 0
    for record in records:
        if record.trace_id not in trace_ids:
            continue
        if record.event == "READ" and record.detail.startswith("users batch"):
            db_reads += 1
        elif record.event == "CACHE_HIT" and record.detail.startswith("recs:"):
            rec_hits += 1
        elif record.event == "CACHE_HIT" and record.detail.startswith("profile cache"):
            profile_hits += 1
    return db_reads, rec_hits, profile_hits


async def benchmark_cache_mode(
    http_client: httpx.AsyncClient, rec_url: str, query_users: list[str], cache_mode: str
) -> CacheResult:
    """Run an identical query sequence under one cache_mode and collect latency + trace metrics."""
    latencies: list[float] = []
    trace_ids: set[str] = set()
    for user_id in query_users:
        trace_context = new_trace(sampled=False)
        trace_ids.add(trace_context.trace_id)
        params = {
            "user_id": user_id,
            "latitude": 37.7749,
            "longitude": -122.4194,
            "limit": 20,
            "cache_mode": cache_mode,
        }
        started_ns = time.perf_counter_ns()
        response = await traced_request(http_client, "GET", rec_url, trace_context, params=params)
        response.raise_for_status()
        latencies.append((time.perf_counter_ns() - started_ns) / 1_000_000)
    db_reads, rec_hits, profile_hits = count_trace_metrics(trace_ids)
    sorted_lat = sorted(latencies)
    p95 = sorted_lat[min(len(sorted_lat) - 1, int(len(sorted_lat) * 0.95))]
    return CacheResult(cache_mode, len(query_users), statistics.mean(sorted_lat), p95, db_reads, rec_hits, profile_hits)


def print_table(results: list[CacheResult]) -> None:
    """Print before/after cache performance comparison table."""
    header = f"{'cache_mode':<12} {'queries':>8} {'avg_ms':>9} {'p95_ms':>9} {'db_reads':>9} {'rec_hits':>9} {'prof_hits':>10}"
    print("\n=== Experiment 3: Discovery & Profile Caching (Sections 4.2, 6.1, 6.4) ===")
    print(header)
    print("-" * len(header))
    for row in results:
        print(
            f"{row.cache_mode:<12} {row.queries:>8} {row.avg_ms:>9.2f} {row.p95_ms:>9.2f} "
            f"{row.db_batch_reads:>9} {row.rec_cache_hits:>9} {row.profile_cache_hits:>10}"
        )


async def main() -> None:
    parser = argparse.ArgumentParser(description="Compare uncached, profile-cached, and full-cached discovery.")
    parser.add_argument("--users", type=int, default=80)
    parser.add_argument("--queries", type=int, default=60)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--mode", choices=("all", "none", "profile", "full"), default="all")
    args = parser.parse_args()
    settings = Settings()
    configure_tracing("experiment", "discovery-cache")
    modes = ["none", "profile", "full"] if args.mode == "all" else [args.mode]
    async with httpx.AsyncClient(timeout=15.0) as http_client:
        user_ids = await seed_spatial_users(http_client, settings.profile_service_url, args.users, args.seed)
        rng = random.Random(args.seed)
        query_users = [rng.choice(user_ids[:10]) for _ in range(args.queries)]
        rec_url = f"{settings.recommendation_service_url}/recommendations"
        results = [await benchmark_cache_mode(http_client, rec_url, query_users, mode) for mode in modes]
    print_table(results)


if __name__ == "__main__":
    asyncio.run(main())
