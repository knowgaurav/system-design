"""Run two creators through separate competing workers; trace the first upload."""

import asyncio
from pathlib import Path

import httpx
from upload import upload_video, video_parts

from design_youtube.models import ContentObject
from design_youtube.tracing import configure_tracing, new_trace, print_trace, traced_request


async def main() -> None:
    configure_tracing("creator", "demo")
    trace = new_trace(sampled=True)
    async with httpx.AsyncClient(timeout=30) as client:
        async with asyncio.TaskGroup() as group:
            first = group.create_task(upload_video(client, "System design streaming", trace))
            second = group.create_task(upload_video(client, "System design caching", new_trace()))
        video = first.result()
        raw = await traced_request(client, "GET", video.raw_file_url, trace)
        assert ContentObject.model_validate_json(raw.content).content == "".join(video_parts())
        await asyncio.to_thread(Path("logs/latest_video.json").write_text, video.model_dump_json())
        print(f"Both videos live: {video.video_id}, {second.result().video_id}")
    print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
