"""Creator-side multipart upload and polling helpers (chapter 3.2)."""

import asyncio
import random

import httpx

from design_youtube.models import ContentObject, UploadRequest, UploadStarted, VideoMetadata, VideoStatus
from design_youtube.settings import GATEWAY
from design_youtube.tracing import TraceContext, traced_request


def video_parts(seed: int = 42) -> list[str]:
    generator = random.Random(seed)
    return ["".join(generator.choices("abcdef0123456789", k=65536)) for _ in range(4)]


async def start_upload(client: httpx.AsyncClient, title: str, trace: TraceContext) -> UploadStarted:
    request = UploadRequest(title=title, tags=["system design", "video"])
    response = await traced_request(client, "POST", f"{GATEWAY}/videos/upload", trace, json=request.model_dump())
    response.raise_for_status()
    return UploadStarted.model_validate_json(response.content)


async def upload_video_parts(
    client: httpx.AsyncClient, upload: UploadStarted, parts: list[str], trace: TraceContext, start: int = 0
) -> int:
    transferred = 0
    for number in range(start, len(parts)):
        part = ContentObject(content=parts[number])
        response = await traced_request(client, "PUT", f"{upload.upload_url}/{number}", trace, json=part.model_dump())
        response.raise_for_status()
        transferred += len(part.content)
    return transferred


async def finish_upload(client: httpx.AsyncClient, upload: UploadStarted, trace: TraceContext) -> None:
    response = await traced_request(client, "POST", f"{upload.upload_url}/complete", trace)
    response.raise_for_status()
    response = await traced_request(client, "POST", f"{GATEWAY}/videos/{upload.video_id}/process", trace)
    response.raise_for_status()


async def read_video(client: httpx.AsyncClient, video_id: int, trace: TraceContext) -> VideoMetadata:
    response = await traced_request(client, "GET", f"{GATEWAY}/videos/{video_id}", trace)
    response.raise_for_status()
    return VideoMetadata.model_validate_json(response.content)


async def wait_video_live(client: httpx.AsyncClient, video_id: int, trace: TraceContext) -> VideoMetadata:
    async with asyncio.timeout(15):
        while True:
            video = await read_video(client, video_id, trace)
            if video.status == VideoStatus.LIVE:
                return video
            await asyncio.sleep(0.1)


async def upload_video(client: httpx.AsyncClient, title: str, trace: TraceContext) -> VideoMetadata:
    upload = await start_upload(client, title, trace)
    processing = await read_video(client, upload.video_id, trace)
    assert processing.status == VideoStatus.PROCESSING
    await upload_video_parts(client, upload, video_parts(), trace)
    await finish_upload(client, upload, trace)
    return await wait_video_live(client, upload.video_id, trace)
