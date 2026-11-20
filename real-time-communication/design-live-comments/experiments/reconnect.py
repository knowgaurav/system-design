"""Read API: live-only reconnection versus Last-Event-ID catch-up."""

import asyncio
import random
import time
from uuid import uuid4

import httpx

from design_live_comments.client import connect_viewer, post
from design_live_comments.tracing import configure_tracing


async def main() -> None:
    configure_tracing("experiment", "reconnect")
    print(
        f"{'mode':<15} {'offline':>8} {'recovered':>10} {'missed':>7} {'duplicates':>11} {'finish ms':>10}"
    )
    async with httpx.AsyncClient(timeout=15) as http:
        for resume in (False, True):
            generator = random.Random(42)
            stream_id = "exp-reconnect-" + uuid4().hex[:8]
            async with connect_viewer(http, 8101, stream_id, sampled=False) as viewer:
                await post(http, stream_id, "Checkpoint", sampled=False)
                await viewer.comments(1)
                checkpoint = viewer.cursor
            offline_ids: set[str] = set()
            for _ in range(5):
                accepted, _ = await post(
                    http, stream_id, f"Offline {generator.randrange(1000)}", sampled=False
                )
                offline_ids.add(accepted.comment.comment_id)
            started = time.perf_counter_ns()
            async with connect_viewer(
                http, 8103, stream_id, checkpoint if resume else None, sampled=False
            ) as viewer:
                await post(http, stream_id, "Live after reconnect", sampled=False)
                comments = await viewer.comments(6 if resume else 1)
            elapsed = (time.perf_counter_ns() - started) / 1_000_000
            received_ids = [envelope.payload.comment_id for envelope in comments]
            recovered = len(offline_ids.intersection(received_ids))
            duplicates = len(received_ids) - len(set(received_ids))
            assert recovered == (5 if resume else 0)
            label = "Last-Event-ID" if resume else "live-only"
            print(
                f"{label:<15} {5:>8} {recovered:>10} {5 - recovered:>7} {duplicates:>11} {elapsed:>10.1f}"
            )


if __name__ == "__main__":
    asyncio.run(main())
