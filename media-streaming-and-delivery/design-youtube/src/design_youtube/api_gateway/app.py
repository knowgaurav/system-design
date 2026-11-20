"""API Gateway (3.1/3.2/6.3): forward_control_request routes upload, metadata, and search."""

from fastapi import APIRouter, Request, Response

from design_youtube import wiring
from design_youtube.settings import METADATA, SEARCH, UPLOAD
from design_youtube.tracing import traced_request

router = APIRouter()


@router.api_route("/{path:path}", methods=["GET", "POST", "PUT"])
async def forward_control_request(path: str, request: Request, trace: wiring.Trace) -> Response:
    """Control flow, step 1: route requests to upload or metadata services."""
    destination = METADATA
    if path == "videos/upload" or path.endswith("/process"):
        destination = UPLOAD
    if path == "search":
        destination = SEARCH
    response = await traced_request(
        wiring.http_client,
        request.method,
        f"{destination}/{path}",
        trace,
        content=await request.body(),
        params=request.query_params,
        extra_headers={"content-type": "application/json"},
    )
    return Response(response.content, response.status_code, media_type="application/json")


app = wiring.create_app(router)
