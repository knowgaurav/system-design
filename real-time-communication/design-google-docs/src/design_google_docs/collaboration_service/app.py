"""Collaboration Service: the brain of real-time editing (chapter sections 3.4, 3.5, 6.1).

Flow of a single edit, steps 4 and 5:
1. consume_operations_from_message_queue            4a  take the next operation from this service's queue
2. transform_operation_against_concurrent_operations  4b  rewrite it against operations committed since the client's version
3. apply_operation_to_cached_document               4c  apply it to the cached document, read from the store on a miss
4. append_operation_to_version_history              4d  persist the content and append to the version history
5. publish_operation_to_websocket_servers            5   broadcast the committed operation
"""

from dataclasses import dataclass
from datetime import UTC, datetime

from fastapi import FastAPI

from design_google_docs.message_queue import topic_name_for_document
from design_google_docs.models import (
    CommittedOperation,
    DocumentState,
    EditCommand,
    Operation,
    ServerAction,
    ServerEvent,
)
from design_google_docs.operational_transformation import apply_operation, transform_operation
from design_google_docs.tracing import TraceContext, TraceEvent, TraceMiddleware, trace_event
from design_google_docs.wiring import Resources, build_lifespan, settings


@dataclass(slots=True, frozen=True)
class AppliedOperation:
    committed: CommittedOperation
    content: str


async def consume_operations_from_message_queue(resources: Resources) -> None:
    """Edit flow, step 4a: take each operation from this service's queue and run steps 4b to 5."""
    queue_name = f"docs:edits:{settings.shard}"
    last_entry_id = await resources.message_queue.read_last_entry_id(queue_name)
    while True:
        edit_commands = await resources.message_queue.read_edit_commands(queue_name, last_entry_id)
        for entry_id, envelope in edit_commands:
            command = envelope.payload
            trace_context = envelope.trace_context()
            trace_event(TraceEvent.DEQUEUE, trace_context, queue_name, kind=str(command.operation.type))
            operation = await transform_operation_against_concurrent_operations(command, resources, trace_context)
            applied = await apply_operation_to_cached_document(command, operation, resources, trace_context)
            await append_operation_to_version_history(applied, resources, trace_context)
            await publish_operation_to_websocket_servers(applied.committed, resources, trace_context)
            last_entry_id = entry_id


async def transform_operation_against_concurrent_operations(
    command: EditCommand, resources: Resources, trace_context: TraceContext
) -> Operation:
    """Edit flow, step 4b: rewrite the operation against every operation committed after the client's version."""
    concurrent = await resources.document_store.read_versions(command.document_id, command.client_version)
    trace_event(TraceEvent.READ, trace_context, f"document_versions ({len(concurrent)} after {command.client_version})")
    operation = command.operation
    for committed in concurrent:
        operation = transform_operation(operation, committed.operation, earlier_goes_first=True)
    trace_event(TraceEvent.STATE, trace_context, f"OT transformed against {len(concurrent)} concurrent operations")
    return operation


async def apply_operation_to_cached_document(
    command: EditCommand, operation: Operation, resources: Resources, trace_context: TraceContext
) -> AppliedOperation:
    """Edit flow, step 4c: apply the operation to the cached document and give it the next version number."""
    state = await read_current_document(command.document_id, resources, trace_context)
    content = apply_operation(state.content, operation)
    new_state = DocumentState(content=content, version=state.version + 1)
    await resources.caching_layer.write_cached_document(command.document_id, new_state)
    trace_event(TraceEvent.WRITE, trace_context, f"docs:cache:{command.document_id[:8]} (version={new_state.version})")
    committed = CommittedOperation(
        document_id=command.document_id,
        user_id=command.user_id,
        operation=operation,
        server_version=new_state.version,
        created_at=datetime.now(UTC).isoformat(),
    )
    return AppliedOperation(committed=committed, content=content)


async def read_current_document(document_id: str, resources: Resources, trace_context: TraceContext) -> DocumentState:
    """Edit flow, step 4c helper: the cached document, or the content store when the cache is empty."""
    state = await resources.caching_layer.read_cached_document(document_id)
    if state is not None:
        trace_event(TraceEvent.CACHE_HIT, trace_context, f"docs:cache:{document_id[:8]}")
        return state
    trace_event(TraceEvent.CACHE_MISS, trace_context, f"docs:cache:{document_id[:8]}")
    return await resources.document_store.read_document(document_id)


async def append_operation_to_version_history(
    applied: AppliedOperation, resources: Resources, trace_context: TraceContext
) -> None:
    """Edit flow, step 4d: save the content and append the operation to the version history."""
    version = applied.committed.server_version
    await resources.document_store.append_version(
        applied.committed, applied.content, settings.snapshot_every_operations
    )
    trace_event(TraceEvent.WRITE, trace_context, f"document_versions (version={version})")
    if version % settings.snapshot_every_operations == 0:
        trace_event(TraceEvent.WRITE, trace_context, f"document_snapshots (version={version})")


async def publish_operation_to_websocket_servers(
    committed: CommittedOperation, resources: Resources, trace_context: TraceContext
) -> None:
    """Edit flow, step 5: publish the committed operation to every WebSocket server."""
    event = ServerEvent(action=ServerAction.EDIT_BROADCAST, committed=committed)
    topic_name = topic_name_for_document(committed.document_id)
    await resources.message_queue.publish_event(topic_name, event, trace_context)


app = FastAPI(
    title="Collaboration Service",
    lifespan=build_lifespan("collaboration_service", consume_operations_from_message_queue),
)
app.add_middleware(TraceMiddleware)


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "instance": settings.instance_id}
