"""Compare fixed quality and adaptive quality using the same modeled bandwidth."""

import argparse
import asyncio

import httpx

from clients.player import download_manifest, play_video
from clients.upload import upload_video
from design_youtube.tracing import configure_tracing, new_trace
from experiments.common import print_table, selected_arms


async def main(mode: str, bandwidths: list[int]) -> None:
    configure_tracing("experiment", "adaptive_bitrate")
    rows: list[list[str]] = []
    async with httpx.AsyncClient(timeout=30) as client:
        for strategy in selected_arms(mode, ["fixed", "adaptive"]):
            video = await upload_video(client, "Adaptive streaming system design", new_trace())
            trace = new_trace()
            manifest = await download_manifest(client, video, trace)
            playback = await play_video(
                client, manifest, "http://127.0.0.1:8500", trace, bandwidths, fixed=strategy == "fixed"
            )
            completion = playback.elapsed_seconds + playback.buffer_seconds
            average_bitrate = sum(playback.bitrates) / len(playback.bitrates) / 1024
            rows.append([strategy, f"{playback.stall_seconds:.2f}", f"{completion:.2f}", f"{average_bitrate:.1f}"])
    print_table(["strategy", "modeled stalls s", "modeled completion s", "mean Kibit/s"], rows)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mode", choices=["both", "fixed", "adaptive"], default="both")
    parser.add_argument(
        "--bandwidths", type=int, nargs=8, default=[180000, 180000, 1200000, 1200000, 1200000, 90000, 90000, 90000]
    )
    arguments = parser.parse_args()
    if min(arguments.bandwidths) <= 0:
        parser.error("bandwidths must be positive bits per second")
    asyncio.run(main(arguments.mode, arguments.bandwidths))
