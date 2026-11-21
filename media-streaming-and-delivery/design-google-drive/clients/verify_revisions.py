"""Read-only history assertions and trace checks for direct transfer and restoration."""

from uuid import UUID

import asyncpg
from verify_upload import verify_reference_counts

from design_google_drive.settings import settings
from design_google_drive.tracing import (
    TraceContext,
    TraceEvent,
    TracingSettings,
    load_records,
    trace_event,
)
from design_google_drive.wiring import DatabasePool

LOG_DIR = TracingSettings().log_dir


async def verify_version_metadata(database: DatabasePool, file_id: UUID) -> None:
    versions = await database.fetch(
        "SELECT version_number,size,checksum FROM file_versions "
        "WHERE file_id=$1 ORDER BY version_number",
        file_id,
    )
    assert [version["version_number"] for version in versions] == [1, 2, 3]
    assert versions[0]["checksum"] == versions[2]["checksum"]
    assert versions[0]["size"] == versions[2]["size"]
    assert versions[0]["size"] != versions[1]["size"]


async def verify_retained_history(file_id: UUID, trace: TraceContext) -> None:
    async with asyncpg.create_pool(settings.database_url, min_size=1) as database:
        await verify_version_metadata(database, file_id)
        current = await database.fetchval(
            "SELECT latest_version FROM files WHERE file_id=$1", file_id
        )
        assert current == 3
        changes = await database.fetch(
            "SELECT change_type FROM change_log WHERE file_id=$1 ORDER BY position",
            file_id,
        )
        assert [change["change_type"] for change in changes] == [
            "created",
            "modified",
            "modified",
        ]
        await verify_reference_counts(database)
    trace_event(
        TraceEvent.READ,
        trace,
        "history retained=[1,2,3]; restore kept reference counts",
    )


def verify_restore_transfers(restore_trace: TraceContext) -> None:
    records = load_records(LOG_DIR)
    records = [
        record for record in records if record.trace_id == restore_trace.trace_id
    ]
    assert any(record.service == "sync_service" for record in records)
    for record in records:
        assert record.service not in {"cloud_storage", "block_server"}, (
            "Restoration transferred file bytes instead of reusing references"
        )
    trace_event(
        TraceEvent.STATE, restore_trace, "restore uploaded=0 bytes; block requests=0"
    )


def verify_direct_downloads(download_trace: TraceContext) -> None:
    records = load_records(LOG_DIR)
    records = [
        record for record in records if record.trace_id == download_trace.trace_id
    ]
    cloud_reads = 0
    for record in records:
        if record.service == "cloud_storage" and record.event == "READ":
            cloud_reads += 1
        assert record.service != "block_server"
        if record.service == "api_server":
            assert record.event != "CALL", "The API Server proxied a block download"
    assert cloud_reads == 4
    trace_event(
        TraceEvent.STATE, download_trace, "direct storage reads=4; API byte proxy=0"
    )
