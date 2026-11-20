"""Demo Flow 1: Content Ingestion, Transcoding Pipeline, QA, and Open Connect Proactive Push."""

import asyncio

import httpx

from design_netflix.models import ContentMetadata, ContentStatus, EdgeStatus, UploadRequest
from design_netflix.settings import CDN_EDGE_URLS, UPLOAD_URL
from design_netflix.tracing import TraceContext, configure_tracing, new_trace, print_trace, traced_request


def build_demo_uploads() -> tuple[UploadRequest, UploadRequest]:
    proactive = UploadRequest(
        content_id="stranger_things_s5",
        title="Stranger Things S5",
        genre="Sci-Fi",
        raw_payload="S" * 65536,
        proactive_push=True,
        popularity=990,
    )
    lazy = UploadRequest(
        content_id="indie_doc_01",
        title="Deep Ocean Documentary",
        genre="Documentary",
        raw_payload="D" * 65536,
        proactive_push=False,
        popularity=120,
    )
    return proactive, lazy


async def submit_upload(http_client: httpx.AsyncClient, upload: UploadRequest, trace: TraceContext) -> None:
    response = await traced_request(http_client, "POST", f"{UPLOAD_URL}/ingest/upload", trace, json=upload.model_dump())
    response.raise_for_status()


async def wait_for_ready(http_client: httpx.AsyncClient, content_id: str, trace: TraceContext) -> ContentMetadata:
    for _ in range(50):
        response = await traced_request(http_client, "GET", f"{UPLOAD_URL}/ingest/{content_id}", trace)
        response.raise_for_status()
        metadata = ContentMetadata.model_validate(response.json())
        if metadata.status == ContentStatus.READY:
            return metadata
        await asyncio.sleep(0.1)
    raise TimeoutError(f"Content {content_id} did not become ready")


async def inspect_edges(http_client: httpx.AsyncClient, trace: TraceContext) -> list[EdgeStatus]:
    statuses: list[EdgeStatus] = []
    for edge_url in CDN_EDGE_URLS:
        response = await traced_request(http_client, "GET", f"{edge_url}/edge-status", trace)
        response.raise_for_status()
        statuses.append(EdgeStatus.model_validate(response.json()))
    return statuses


async def run_ingestion_demo() -> None:
    configure_tracing("demo_ingestion", "1")
    proactive_trace = new_trace(sampled=True)
    lazy_trace = new_trace(sampled=True)
    proactive, lazy = build_demo_uploads()
    async with httpx.AsyncClient(timeout=15.0) as http_client:
        await submit_upload(http_client, proactive, proactive_trace)
        await submit_upload(http_client, lazy, lazy_trace)
        ready_proactive = await wait_for_ready(http_client, proactive.content_id, proactive_trace)
        ready_lazy = await wait_for_ready(http_client, lazy.content_id, lazy_trace)
        edges = await inspect_edges(http_client, proactive_trace)
    print(
        f"\nReady: {ready_proactive.content_id} ({ready_proactive.duration_seconds}s), {ready_lazy.content_id} ({ready_lazy.duration_seconds}s)"
    )
    for edge in edges:
        print(f"Edge {edge.instance_id} ({edge.region}/{edge.isp}) pre-warmed: {edge.cached_content_ids}")
    print(f"\n--- Hop-by-hop trace for proactive release ({proactive_trace.trace_id}) ---")
    print_trace(proactive_trace.trace_id)


if __name__ == "__main__":
    asyncio.run(run_ingestion_demo())
