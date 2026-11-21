"""Demo Flow 2: Content Discovery, Parallel Fetching, Redis Hot Cache, and Per-Profile Recommendations."""

import asyncio

import httpx

from design_netflix.models import CatalogResponse
from design_netflix.settings import GATEWAY_URL
from design_netflix.tracing import TraceContext, configure_tracing, new_trace, print_trace, traced_request


async def fetch_catalog(
    http_client: httpx.AsyncClient,
    user_id: str,
    profile_id: str,
    trace: TraceContext,
) -> CatalogResponse:
    params = {"user_id": user_id, "profile_id": profile_id}
    response = await traced_request(http_client, "GET", f"{GATEWAY_URL}/catalog", trace, params=params)
    response.raise_for_status()
    return CatalogResponse.model_validate(response.json())


def print_catalog(label: str, catalog: CatalogResponse) -> None:
    print(f"\n=== {label} ({catalog.profile_id}) ===")
    for row in catalog.rows:
        titles = [
            f"{item.title} ({item.progress_percent}%)" if item.progress_percent is not None else item.title
            for item in row.items
        ]
        print(f"  [{row.row_type}] {row.title}: {', '.join(titles)}")


async def run_discovery_demo() -> None:
    configure_tracing("demo_discovery", "1")
    cold_trace = new_trace(sampled=True)
    warm_trace = new_trace(sampled=True)
    kids_trace = new_trace(sampled=True)
    async with httpx.AsyncClient(timeout=15.0) as http_client:
        alice_cold = await fetch_catalog(http_client, "user_standard", "profile_alice", cold_trace)
        alice_warm = await fetch_catalog(http_client, "user_standard", "profile_alice", warm_trace)
        kids_catalog = await fetch_catalog(http_client, "user_standard", "profile_kid", kids_trace)
    print_catalog("Alice (cold Redis cache)", alice_cold)
    print_catalog("Alice (warm Redis cache)", alice_warm)
    print_catalog("Leo Kids Profile (cold start + maturity filter)", kids_catalog)
    print(f"\n--- Hop-by-hop trace: cold cache ({cold_trace.trace_id}) ---")
    print_trace(cold_trace.trace_id)
    print(f"\n--- Hop-by-hop trace: warm cache ({warm_trace.trace_id}) ---")
    print_trace(warm_trace.trace_id)


if __name__ == "__main__":
    asyncio.run(run_discovery_demo())
