"""Sync Service: atomic publication (chapter 4.1, 4.2, and 5.2).

A7a publish_file_version commits a file, version, block references, and change log.
Notification publication and change-log reading arrive with the sync flow.
"""

from uuid import uuid4

from design_google_drive import publication_store
from design_google_drive.models import CommitResult, CompleteUpload
from design_google_drive.tracing import TraceEvent, trace_event
from design_google_drive.wiring import DatabaseDependency, TraceDependency, create_app

app = create_app("sync_service")


@app.post("/versions")
async def publish_file_version(
    upload: CompleteUpload, database: DatabaseDependency, trace: TraceDependency
) -> CommitResult:
    """Upload A7a: publish file metadata and its change position in one transaction."""
    file_id = uuid4()
    version_id = uuid4()
    async with database.acquire() as connection, connection.transaction():
        await publication_store.insert_file_version(
            connection, upload, file_id, version_id
        )
        trace_event(TraceEvent.WRITE, trace, "files + file_versions (uncommitted)")
        await publication_store.insert_version_blocks(connection, upload, version_id)
        trace_event(
            TraceEvent.WRITE, trace, "version_blocks + distinct reference counts"
        )
        position = await publication_store.insert_file_change(
            connection, upload, file_id, version_id, trace.trace_id
        )
        trace_event(TraceEvent.WRITE, trace, f"change_log position={position}")
    trace_event(TraceEvent.STATE, trace, "COMMIT file + version + blocks + change_log")
    return CommitResult(file_id=file_id, version_id=version_id, cursor=str(position))
