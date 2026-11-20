"""Upload (3.2): initiate_video_upload, create_processing_video, enqueue_transcoding_job."""

import time

from fastapi import APIRouter

from design_youtube import wiring
from design_youtube.message_queue import enqueue_job
from design_youtube.models import ContentObject, TranscodingJob, UploadRequest, UploadStarted, VideoMetadata
from design_youtube.settings import METADATA, STORAGE
from design_youtube.tracing import traced_request

router = APIRouter()


@router.post("/videos/upload")
async def initiate_video_upload(request: UploadRequest, trace: wiring.Trace) -> UploadStarted:
    """Upload B1/B1a: allocate a video ID and direct object-storage URL."""
    video_id = time.time_ns()
    video = VideoMetadata(
        **request.model_dump(),
        video_id=video_id,
        raw_file_url=f"{STORAGE}/objects/raw/{video_id}",
        trace_id=trace.trace_id,
    )
    await create_processing_video(video, trace)
    return UploadStarted(video_id=video_id, upload_url=f"{STORAGE}/uploads/{video_id}")


async def create_processing_video(video: VideoMetadata, trace: wiring.Trace) -> None:
    """Upload B3: record processing metadata before returning the upload URL."""
    response = await traced_request(wiring.http_client, "POST", f"{METADATA}/videos", trace, json=video.model_dump())
    response.raise_for_status()


@router.post("/videos/{video_id}/process")
async def enqueue_transcoding_job(video_id: int, trace: wiring.Trace) -> ContentObject:
    """Upload B4: enqueue processing after the client has completed its upload."""
    job = TranscodingJob(video_id=video_id, raw_file_url=f"{STORAGE}/objects/raw/{video_id}")
    await enqueue_job(wiring.redis, "youtube:transcoding", job, trace)
    return ContentObject(content="Video processing started")


app = wiring.create_app(router)
