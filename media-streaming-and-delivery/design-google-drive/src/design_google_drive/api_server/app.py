"""API Server: upload control path (chapter 4.1 and 6.1).

A1 initialize_upload creates upload instructions without publishing a file.
A6 complete_upload calls verify_upload_manifest to check received chunks.
A7 commit_uploaded_file delegates atomic publication to the Sync Service.
Resume read_upload_status reports received and missing chunk numbers.
"""

from uuid import UUID, uuid4

from fastapi import HTTPException

from design_google_drive import upload_store
from design_google_drive.models import (
    CommitResult,
    CompleteUpload,
    UploadInstructions,
    UploadRequest,
    UploadSession,
    UploadStatus,
)
from design_google_drive.settings import settings
from design_google_drive.tracing import TraceEvent, trace_event, traced_request
from design_google_drive.wiring import (
    DatabaseDependency,
    HttpClientDependency,
    TraceDependency,
    create_app,
)

app = create_app("api_server")


@app.post("/files/upload")
async def initialize_upload(
    file: UploadRequest, database: DatabaseDependency, trace: TraceDependency
) -> UploadInstructions:
    """Upload A1: persist instructions while the file remains unpublished."""
    upload_id = uuid4()
    total_chunks = (file.file_size + settings.chunk_size - 1) // settings.chunk_size
    session = UploadSession(
        file=file,
        upload_id=upload_id,
        chunk_size=settings.chunk_size,
        total_chunks=total_chunks,
        upload_url=f"{settings.block_server_url}/files/upload/{upload_id}",
    )
    await upload_store.insert_upload_session(database, session)
    trace_event(TraceEvent.WRITE, trace, f"upload session {upload_id}")
    return UploadInstructions.model_validate(session.model_dump())


@app.get("/files/upload/{upload_id}/status")
async def read_upload_status(
    upload_id: UUID, database: DatabaseDependency, trace: TraceDependency
) -> UploadStatus:
    """Resume step 1: read acknowledged chunks and identify the missing positions."""
    session = await upload_store.read_upload_session(database, upload_id)
    blocks = await upload_store.read_received_chunks(database, upload_id)
    received = [block.block_order for block in blocks]
    missing = [
        number for number in range(session.total_chunks) if number not in received
    ]
    trace_event(TraceEvent.READ, trace, f"chunks received={received} missing={missing}")
    return UploadStatus(
        received_chunks=received,
        missing_chunks=missing,
        total_chunks=session.total_chunks,
    )


async def verify_upload_manifest(
    upload_id: UUID, database: DatabaseDependency, trace: TraceDependency
) -> CompleteUpload:
    """Upload A6a: verify all ordered chunk positions and the declared file size."""
    session = await upload_store.read_upload_session(database, upload_id)
    blocks = await upload_store.read_received_chunks(database, upload_id)
    trace_event(TraceEvent.READ, trace, f"upload manifest chunks={len(blocks)}")
    positions = [block.block_order for block in blocks]
    total_size = sum(block.size for block in blocks)
    if (
        positions != list(range(session.total_chunks))
        or total_size != session.file.file_size
    ):
        trace_event(
            TraceEvent.REJECT, trace, "incomplete upload; file remains invisible"
        )
        raise HTTPException(status_code=409, detail="Upload is incomplete")
    return CompleteUpload(session=session, blocks=blocks)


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
    response.raise_for_status()
    return CommitResult.model_validate(response.json())


@app.post("/files/upload/{upload_id}/complete")
async def complete_upload(
    upload_id: UUID,
    database: DatabaseDependency,
    http_client: HttpClientDependency,
    trace: TraceDependency,
) -> CommitResult:
    """Upload A6: check the complete manifest, then publish it atomically."""
    upload = await verify_upload_manifest(upload_id, database, trace)
    return await commit_uploaded_file(upload, http_client, trace)
