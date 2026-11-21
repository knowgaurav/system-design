"""Observe direct block downloads, immutable history, and restoring v1 as v3."""

import asyncio
import random

import httpx
from demo_upload import create_demo_file
from revisions import download_expected_version, restore_file_version, upload_revision
from verify_revisions import (
    verify_direct_downloads,
    verify_restore_transfers,
    verify_retained_history,
)

from design_google_drive.models import CommitResult
from design_google_drive.tracing import (
    TraceContext,
    configure_tracing,
    new_trace,
    print_trace,
)


async def create_and_read_history(
    http_client: httpx.AsyncClient,
    original: bytes,
    modified: bytes,
    trace: TraceContext,
) -> CommitResult:
    created = await upload_revision(http_client, original, new_trace(parent=trace))
    first_download = new_trace(parent=trace)
    await download_expected_version(
        http_client, created.file_id, 1, original, first_download
    )
    verify_direct_downloads(first_download)
    updated = await upload_revision(
        http_client, modified, new_trace(parent=trace), created.file_id, 1
    )
    assert updated.file_id == created.file_id and updated.version_number == 2
    await download_expected_version(
        http_client, created.file_id, 1, original, new_trace(parent=trace)
    )
    latest = await download_expected_version(
        http_client, created.file_id, None, modified, new_trace(parent=trace)
    )
    assert latest.version_number == 2
    return updated


async def restore_and_read_history(
    http_client: httpx.AsyncClient,
    current: CommitResult,
    original: bytes,
    modified: bytes,
    trace: TraceContext,
) -> None:
    restore_trace = new_trace(parent=trace)
    restored = await restore_file_version(
        http_client, current.file_id, 1, 2, restore_trace
    )
    assert restored.file_id == current.file_id and restored.version_number == 3
    verify_restore_transfers(restore_trace)
    latest = await download_expected_version(
        http_client, current.file_id, None, original, new_trace(parent=trace)
    )
    assert latest.version_number == 3
    await download_expected_version(
        http_client, current.file_id, 2, modified, new_trace(parent=trace)
    )
    await verify_retained_history(current.file_id, trace)


async def run_demo() -> None:
    configure_tracing("client", "download")
    trace = new_trace(sampled=True)
    original = create_demo_file()
    modified = original[: 2 * 65536] + random.Random(99).randbytes(8192)
    async with httpx.AsyncClient() as http_client:
        current = await create_and_read_history(http_client, original, modified, trace)
        await restore_and_read_history(http_client, current, original, modified, trace)
    print("PASS: direct parallel downloads; v1/v2 remain readable; v1 restored as v3")
    print("PASS: per-version sizes/checksums correct; restore uploaded zero bytes")
    print(f"file_id={current.file_id} trace={trace.trace_id}")
    print_trace(trace.trace_id)


if __name__ == "__main__":
    asyncio.run(run_demo())
