"""Search (6.3): indexing and query flows.
D2 consume_video_update -> D3 index_video_metadata.
D4 parse_search_query -> D5 find_matching_videos -> D6 rank_video_results.
search_videos orchestrates D4-D6.
"""

import asyncio
import re
from operator import attrgetter

from fastapi import APIRouter

from design_youtube import wiring
from design_youtube.message_queue import dequeue_job
from design_youtube.models import VideoMetadata
from design_youtube.settings import settings
from design_youtube.tracing import TraceContext, TraceEnvelope, trace_event

router = APIRouter()
documents: dict[int, VideoMetadata] = {}
postings: dict[str, set[int]] = {}


async def consume_video_update() -> None:
    """Search D2: consume metadata asynchronously, with configurable indexing latency."""
    while True:
        envelope = TraceEnvelope[VideoMetadata].model_validate_json(
            await dequeue_job(wiring.redis, "youtube:video_updates")
        )
        trace_event("DEQUEUE", envelope.trace_context(), "video_updates")
        await asyncio.sleep(settings.index_delay)
        index_video_metadata(envelope.payload, envelope.trace_context())


def index_video_metadata(video: VideoMetadata, trace: TraceContext) -> None:
    """Search D3: replace a document's postings when its metadata changes."""
    for video_ids in postings.values():
        video_ids.discard(video.video_id)
    documents[video.video_id] = video
    for term in parse_search_query(" ".join([video.title, video.description, *video.tags])):
        postings.setdefault(term, set()).add(video.video_id)
    trace_event("WRITE", trace, f"index video={video.video_id}")


def parse_search_query(query: str) -> list[str]:
    """Search D4: normalize text into alphanumeric query terms."""
    return re.findall(r"[a-z0-9]+", query.lower())


def find_matching_videos(terms: list[str], trace: TraceContext) -> set[int]:
    """Search D5: intersect postings so each result contains all query terms."""
    matches = set(documents)
    for term in terms:
        matches.intersection_update(postings.get(term, set()))
    trace_event("READ", trace, f"inverted index matches={len(matches)}")
    return matches


def rank_video_results(matches: set[int]) -> list[VideoMetadata]:
    """Search D6: rank matching documents by view count, then video ID."""
    videos = [documents[video_id] for video_id in matches]
    return sorted(videos, key=attrgetter("view_count", "video_id"), reverse=True)


@router.get("/search")
async def search_videos(query: str, trace: wiring.Trace) -> list[VideoMetadata]:
    """Search D4-D6: parse terms, read matching postings, and rank the documents."""
    terms = parse_search_query(query)
    matches = find_matching_videos(terms, trace)
    return rank_video_results(matches)


app = wiring.create_app(router, consume_video_update)
