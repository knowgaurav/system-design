"""API Gateway (4.2, 4.3): forward_user_request routes metadata and playback control calls."""

from fastapi import APIRouter, HTTPException, Request, Response, status

from design_netflix import wiring
from design_netflix.settings import CATALOG_URL, PLAYBACK_URL
from design_netflix.tracing import traced_request

router = APIRouter()


def resolve_upstream_url(path: str) -> str:
    """Flow 2 step 2.1 & Flow 3 step 3.1: map user API path to its owning backend service."""
    if path.startswith("/catalog"):
        return f"{CATALOG_URL}{path}"
    if path.startswith(("/playback", "/progress")):
        return f"{PLAYBACK_URL}{path}"
    raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"No route for {path}")


@router.api_route("/{path:path}", methods=["GET", "POST"])
async def forward_user_request(path: str, request: Request, trace: wiring.Trace) -> Response:
    """Flow 2 step 2.1 & Flow 3 step 3.1: forward user request with propagated trace headers."""
    upstream_url = resolve_upstream_url(f"/{path}")
    body = await request.body()
    response = await traced_request(
        wiring.http_client,
        request.method,
        upstream_url,
        trace,
        params=dict(request.query_params),
        content=body if body else None,
        extra_headers={"content-type": request.headers.get("content-type", "application/json")},
    )
    return Response(content=response.content, status_code=response.status_code, media_type="application/json")


app = wiring.create_app(router)
