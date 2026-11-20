"""Compare restarting a whole upload with retaining already completed parts."""

import argparse
import asyncio

import httpx

from clients.upload import finish_upload, start_upload, upload_video_parts, video_parts, wait_video_live
from design_youtube.models import ContentObject
from design_youtube.tracing import configure_tracing, new_trace, traced_request
from experiments.common import print_table, selected_arms


async def run_arm(client: httpx.AsyncClient, strategy: str, seed: int) -> list[str]:
    trace = new_trace()
    upload = await start_upload(client, "Resumable system design video", trace)
    parts = video_parts(seed)
    transferred = await upload_video_parts(client, upload, parts[:2], trace)
    start_part = 0
    if strategy == "resume":
        start_part = 2
    transferred += await upload_video_parts(client, upload, parts, trace, start=start_part)
    await finish_upload(client, upload, trace)
    video = await wait_video_live(client, upload.video_id, trace)
    response = await traced_request(client, "GET", video.raw_file_url, trace)
    response.raise_for_status()
    assert ContentObject.model_validate_json(response.content).content == "".join(parts)
    return [strategy, str(2 + len(parts) - start_part), str(transferred), "yes"]


async def main(mode: str, seed: int) -> None:
    configure_tracing("experiment", "upload_resume")
    rows: list[list[str]] = []
    async with httpx.AsyncClient(timeout=30) as client:
        for strategy in selected_arms(mode, ["restart", "resume"]):
            rows.append(await run_arm(client, strategy, seed))
    print_table(["strategy", "part PUTs", "media bytes", "assembled correctly"], rows)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mode", choices=["both", "restart", "resume"], default="both")
    parser.add_argument("--seed", type=int, default=42)
    arguments = parser.parse_args()
    asyncio.run(main(arguments.mode, arguments.seed))
