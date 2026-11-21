"""Sync Service: atomic publication (chapter 4.1, 4.2, and 5.2).

A7a publish_file_version commits a file, version, block references, and change log.
B5 record_file_version advances the current file and retains immutable history.
detect_version_conflict checks the base while the file row is locked (6.3).
Notification publication and change-log reading arrive with the sync flow.
"""

from uuid import uuid4

from fastapi import HTTPException

from design_google_drive import metadata_store, publication_store
from design_google_drive.models import CommitResult, CompleteUpload, FileVersion
from design_google_drive.tracing import TraceEvent, trace_event
from design_google_drive.wiring import (
    DatabaseConnection,
    DatabaseDependency,
    TraceDependency,
    create_app,
)

app = create_app("sync_service")


@app.post("/versions")
async def publish_file_version(
    upload: CompleteUpload, database: DatabaseDependency, trace: TraceDependency
) -> CommitResult:
    """Upload A7a: publish file metadata and its change position in one transaction."""
    async with database.acquire() as connection, connection.transaction():
        version = await record_file_version(upload, connection, trace)
        await publication_store.insert_version_blocks(
            connection, upload, version.version_id
        )
        trace_event(
            TraceEvent.WRITE, trace, "version_blocks + distinct reference counts"
        )
        position = await publication_store.insert_file_change(
            connection, upload, version, trace.trace_id
        )
        trace_event(TraceEvent.WRITE, trace, f"change_log position={position}")
    trace_event(TraceEvent.STATE, trace, "COMMIT file + version + blocks + change_log")
    return CommitResult(
        file_id=version.file_id,
        version_id=version.version_id,
        version_number=version.version_number,
        cursor=str(position),
    )


def detect_version_conflict(
    base_version: int, latest_version: int, trace: TraceDependency
) -> None:
    """Revision B5b: refuse a stale base before changing the current file."""
    if base_version != latest_version:
        trace_event(
            TraceEvent.REJECT, trace, f"base={base_version} latest={latest_version}"
        )
        raise HTTPException(status_code=409, detail="Stale base version")


async def record_file_version(
    upload: CompleteUpload, database: DatabaseConnection, trace: TraceDependency
) -> FileVersion:
    """Revision B5c: advance current metadata and insert an immutable version."""
    file_id = upload.file.file_id or uuid4()
    latest = await metadata_store.read_current_version(database, file_id)
    trace_event(TraceEvent.READ, trace, f"current version={latest}; locked if existing")
    detect_version_conflict(upload.file.base_version, latest, trace)
    version = FileVersion(
        file_id=file_id,
        version_id=uuid4(),
        version_number=latest + 1,
        file_name=upload.file.file_name,
        file_size=upload.file.file_size,
        checksum=upload.file.checksum,
    )
    await metadata_store.write_current_file(database, upload.file, version)
    await publication_store.insert_file_version(database, upload, version)
    trace_event(
        TraceEvent.WRITE,
        trace,
        f"files + file_versions v{version.version_number} (uncommitted)",
    )
    return version
