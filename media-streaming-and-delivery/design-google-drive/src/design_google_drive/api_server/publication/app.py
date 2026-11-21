"""API Server: shared publication hop for uploads and restores (chapter 4.1).

A7 commit_uploaded_file forwards a verified version manifest to the Sync Service.
"""

from fastapi import HTTPException

from design_google_drive.models import CommitResult, CompleteUpload
from design_google_drive.settings import settings
from design_google_drive.tracing import traced_request
from design_google_drive.wiring import HttpClientDependency, TraceDependency


async def commit_uploaded_file(
    upload: CompleteUpload, http_client: HttpClientDependency, trace: TraceDependency
) -> CommitResult:
    """Upload A7: send the complete manifest to the metadata transaction owner."""
    response = await traced_request(
        http_client,
        "POST",
        f"{settings.sync_service_url}/versions",
        trace,
        json=upload.model_dump(mode="json"),
    )
    if response.status_code == 409:
        raise HTTPException(status_code=409, detail="Stale base version")
    response.raise_for_status()
    return CommitResult.model_validate(response.json())
