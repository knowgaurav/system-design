"""Flow 1 demo: create and read a dating profile, indexing coordinates in Redis GEO."""

import asyncio
from typing import Any

import httpx

from design_tinder.settings import Settings
from design_tinder.tracing import configure_tracing, new_trace, print_trace, traced_request

SAMPLE_PROFILE: dict[str, Any] = {
    "name": "Alex",
    "bio": "Coffee enthusiast. Dog person. Love hiking on weekends.",
    "photos": [
        "https://cdn.datingapp.com/photos/u_alex/1.jpg",
        "https://cdn.datingapp.com/photos/u_alex/2.jpg",
    ],
    "birth_date": "1995-03-15",
    "gender": "female",
    "latitude": 37.7749,
    "longitude": -122.4194,
    "preferences": {
        "age_range": {"min": 25, "max": 35},
        "gender_preference": ["male"],
        "max_distance_km": 50,
    },
}


async def run_profile_demo() -> None:
    """Drive Flow 1 (Profile Management) end to end and print the merged trace."""
    settings = Settings()
    configure_tracing("client", "demo-profile")
    trace_context = new_trace(sampled=True)
    profile_url = f"{settings.profile_service_url}/users/u_alex/profile"

    async with httpx.AsyncClient(timeout=10.0) as http_client:
        create_response = await traced_request(http_client, "PUT", profile_url, trace_context, json=SAMPLE_PROFILE)
        create_response.raise_for_status()
        read_response = await traced_request(http_client, "GET", profile_url, trace_context)
        read_response.raise_for_status()

    print("\n--- Flow 1 Trace (Profile Management) ---")
    print_trace(trace_context.trace_id)


if __name__ == "__main__":
    asyncio.run(run_profile_demo())
