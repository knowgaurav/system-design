"""Flow 2 demo: geospatial discovery with Redis GEO, mutual preference filtering, and cache hit."""

import asyncio
from typing import Any

import httpx

from design_tinder.settings import Settings
from design_tinder.tracing import configure_tracing, new_trace, print_trace, traced_request

SEED_USERS: list[tuple[str, dict[str, Any]]] = [
    (
        "u_alex",
        {
            "name": "Alex",
            "bio": "Coffee and trail running.",
            "photos": ["https://cdn.datingapp.com/u_alex/1.jpg"],
            "birth_date": "1996-05-10",
            "gender": "female",
            "latitude": 37.7749,
            "longitude": -122.4194,
            "preferences": {"age_range": {"min": 25, "max": 35}, "gender_preference": ["male"], "max_distance_km": 50},
        },
    ),
    (
        "u_jordan",
        {
            "name": "Jordan",
            "bio": "Software engineer by day, amateur chef by night.",
            "photos": ["https://cdn.datingapp.com/u_jordan/1.jpg", "https://cdn.datingapp.com/u_jordan/2.jpg"],
            "birth_date": "1995-08-20",
            "gender": "male",
            "latitude": 37.7897,
            "longitude": -122.4014,
            "preferences": {
                "age_range": {"min": 24, "max": 34},
                "gender_preference": ["female"],
                "max_distance_km": 50,
            },
        },
    ),
    (
        "u_far",
        {
            "name": "FarAway",
            "bio": "Living in Los Angeles (outside 50km radius).",
            "photos": ["https://cdn.datingapp.com/u_far/1.jpg"],
            "birth_date": "1994-01-12",
            "gender": "male",
            "latitude": 34.0522,
            "longitude": -118.2437,
            "preferences": {
                "age_range": {"min": 24, "max": 35},
                "gender_preference": ["female"],
                "max_distance_km": 50,
            },
        },
    ),
    (
        "u_wrong_age",
        {
            "name": "TooOld",
            "bio": "Nearby in SF, outside Alex's age range.",
            "photos": ["https://cdn.datingapp.com/u_wrong_age/1.jpg"],
            "birth_date": "1975-02-01",
            "gender": "male",
            "latitude": 37.7800,
            "longitude": -122.4100,
            "preferences": {
                "age_range": {"min": 24, "max": 45},
                "gender_preference": ["female"],
                "max_distance_km": 50,
            },
        },
    ),
]


async def run_discovery_demo() -> None:
    """Seed SF/LA profiles, then run cold (cache miss) and warm (cache hit) discovery queries."""
    settings = Settings()
    configure_tracing("client", "demo-discovery")
    seed_trace = new_trace(sampled=False)
    cold_trace = new_trace(sampled=True)
    warm_trace = new_trace(sampled=True)

    async with httpx.AsyncClient(timeout=10.0) as http_client:
        for user_id, payload in SEED_USERS:
            url = f"{settings.profile_service_url}/users/{user_id}/profile"
            response = await traced_request(http_client, "PUT", url, seed_trace, json=payload)
            response.raise_for_status()
        rec_url = f"{settings.recommendation_service_url}/recommendations"
        params = {"user_id": "u_alex", "latitude": 37.7749, "longitude": -122.4194, "limit": 10}
        cold_resp = await traced_request(http_client, "GET", rec_url, cold_trace, params=params)
        cold_resp.raise_for_status()
        warm_resp = await traced_request(http_client, "GET", rec_url, warm_trace, params=params)
        warm_resp.raise_for_status()

    print("\n--- Flow 2a Trace (Cold Discovery: GEO + Filter + Profile Cache Miss -> Populate) ---")
    print_trace(cold_trace.trace_id)
    print("\n--- Flow 2b Trace (Warm Discovery: Recommendation Cache Hit) ---")
    print_trace(warm_trace.trace_id)
    print(f"\nReturned cards: {cold_resp.json()['profiles']}")


if __name__ == "__main__":
    asyncio.run(run_discovery_demo())
