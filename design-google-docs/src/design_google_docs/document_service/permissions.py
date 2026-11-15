"""Document Service, document flow step 2 (chapter section 4.1): look up what a user may do."""

from fastapi import HTTPException

from design_google_docs.document_store import DocumentStore
from design_google_docs.models import Permission
from design_google_docs.tracing import TraceContext, TraceEvent, trace_event


async def check_document_permission(
    document_id: str, user_id: str, document_store: DocumentStore, trace_context: TraceContext
) -> Permission:
    """Document flow, step 2: look up what this user may do with the document."""
    permission = await document_store.read_permission(document_id, user_id)
    trace_event(TraceEvent.READ, trace_context, f"document_permissions (user={user_id})")
    if permission is None:
        trace_event(TraceEvent.REJECT, trace_context, f"{user_id} has no permission")
        raise HTTPException(status_code=403)
    return permission
