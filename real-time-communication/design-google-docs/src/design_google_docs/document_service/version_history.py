"""Document Service: version history flow (chapter section 6.2).

Version history flow:
1. list_document_versions            5.7  list the committed operations after a version
2. find_nearest_snapshot             6.2  newest snapshot at or before the target version
3. replay_operations_from_snapshot   6.2  apply the operations after that snapshot, in order
4. restore_version                   6.2  queue a replace_all operation so the restore is a new version
"""

from fastapi import APIRouter

from design_google_docs.document_service.permissions import check_document_permission
from design_google_docs.document_store import DocumentStore
from design_google_docs.models import (
    CommittedOperation,
    DocumentState,
    EditCommand,
    Operation,
    OperationType,
    Queued,
    ReconstructedVersion,
    RestoreRequest,
)
from design_google_docs.operational_transformation import apply_operation
from design_google_docs.tracing import TraceContext, TraceEvent, trace_event
from design_google_docs.wiring import ResourcesDependency, TraceDependency, UserIdHeader

router = APIRouter()


@router.get("/documents/{document_id}/versions")
async def list_document_versions(
    document_id: str,
    user_id: UserIdHeader,
    resources: ResourcesDependency,
    trace_context: TraceDependency,
    after_version: int = 0,
) -> list[CommittedOperation]:
    """Version history flow, step 1: list the committed operations after a version."""
    await check_document_permission(document_id, user_id, resources.document_store, trace_context)
    versions = await resources.document_store.read_versions(document_id, after_version)
    trace_event(TraceEvent.READ, trace_context, f"document_versions ({len(versions)} after {after_version})")
    return versions


async def find_nearest_snapshot(
    document_id: str, version: int, use_snapshots: bool, document_store: DocumentStore, trace_context: TraceContext
) -> DocumentState:
    """Version history flow, step 2: find the newest snapshot at or before the target version."""
    newest_allowed_snapshot = version if use_snapshots else 0
    snapshot = await document_store.read_snapshot_at_or_before(document_id, newest_allowed_snapshot)
    trace_event(TraceEvent.READ, trace_context, f"document_snapshots (version={snapshot.version})")
    return snapshot


async def replay_operations_from_snapshot(
    document_id: str,
    snapshot: DocumentState,
    version: int,
    document_store: DocumentStore,
    trace_context: TraceContext,
) -> ReconstructedVersion:
    """Version history flow, step 3: apply the operations after the snapshot, in version order."""
    operations = await document_store.read_versions(document_id, snapshot.version, version)
    content = snapshot.content
    for committed in operations:
        content = apply_operation(content, committed.operation)
    trace_event(TraceEvent.READ, trace_context, f"document_versions ({len(operations)} replayed)")
    return ReconstructedVersion(
        content=content, version=version, snapshot_version=snapshot.version, replayed_operations=len(operations)
    )


@router.get("/documents/{document_id}/versions/{version}")
async def view_past_version(
    document_id: str,
    version: int,
    user_id: UserIdHeader,
    resources: ResourcesDependency,
    trace_context: TraceDependency,
    use_snapshots: bool = True,
) -> ReconstructedVersion:
    """Version history flow, steps 2 and 3: rebuild the document as it was at a version."""
    store = resources.document_store
    await check_document_permission(document_id, user_id, store, trace_context)
    snapshot = await find_nearest_snapshot(document_id, version, use_snapshots, store, trace_context)
    return await replay_operations_from_snapshot(document_id, snapshot, version, store, trace_context)


@router.post("/documents/{document_id}/restore", status_code=202)
async def restore_version(
    document_id: str,
    body: RestoreRequest,
    user_id: UserIdHeader,
    resources: ResourcesDependency,
    trace_context: TraceDependency,
) -> Queued:
    """Version history flow, step 4: queue a replace_all operation so the restore is a new version."""
    store = resources.document_store
    await check_document_permission(document_id, user_id, store, trace_context)
    snapshot = await find_nearest_snapshot(document_id, body.version, True, store, trace_context)
    past = await replay_operations_from_snapshot(document_id, snapshot, body.version, store, trace_context)
    current = await store.read_document(document_id)
    operation = Operation(type=OperationType.REPLACE_ALL, content=past.content)
    command = EditCommand(document_id=document_id, user_id=user_id, operation=operation, client_version=current.version)
    queue_name = await resources.message_queue.add_edit_command(command, trace_context)
    return Queued(queue_name=queue_name)
