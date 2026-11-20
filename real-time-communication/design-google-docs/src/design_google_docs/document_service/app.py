"""Document Service: document flow (chapter sections 4.1, 4.2, 5).

Document flow:
1. create_document             5.1  create the document, the caller becomes its owner
2. check_document_permission   4.1  look up what the caller may do (permissions.py)
3. get_document_content        5.3  read the content through the caching layer
4. share_document_with_user    5.5  the owner grants a permission to another user
5. get_sharing_settings        5.6  list who has which permission

The version history flow (section 6.2) lives in version_history.py.
"""

from uuid import uuid4

from fastapi import FastAPI, HTTPException

from design_google_docs.document_service.permissions import check_document_permission
from design_google_docs.document_service.version_history import router as version_history_router
from design_google_docs.models import CreatedDocument, CreateDocument, DocumentContent, Permission, ShareRequest
from design_google_docs.tracing import TraceEvent, TraceMiddleware, trace_event
from design_google_docs.wiring import ResourcesDependency, TraceDependency, UserIdHeader, build_lifespan, settings

app = FastAPI(title="Document Service", lifespan=build_lifespan("documents"))
app.add_middleware(TraceMiddleware)
app.include_router(version_history_router)


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok", "instance": settings.instance_id}


@app.post("/documents", status_code=201)
async def create_document(
    body: CreateDocument, user_id: UserIdHeader, resources: ResourcesDependency, trace_context: TraceDependency
) -> CreatedDocument:
    """Document flow, step 1: create the document and make the caller its owner."""
    document_id = uuid4().hex
    await resources.document_store.insert_document(document_id, body.title, user_id)
    trace_event(TraceEvent.WRITE, trace_context, f"documents (document_id={document_id[:8]})")
    return CreatedDocument(document_id=document_id)


@app.get("/documents/{document_id}/content")
async def get_document_content(
    document_id: str, user_id: UserIdHeader, resources: ResourcesDependency, trace_context: TraceDependency
) -> DocumentContent:
    """Document flow, step 3: read the content from the cache, falling back to the content store."""
    store = resources.document_store
    permission = await check_document_permission(document_id, user_id, store, trace_context)
    state = await resources.caching_layer.read_cached_document(document_id)
    if state is None:
        trace_event(TraceEvent.CACHE_MISS, trace_context, f"docs:cache:{document_id[:8]}")
        state = await store.read_document(document_id)
        trace_event(TraceEvent.READ, trace_context, "document_content")
    else:
        trace_event(TraceEvent.CACHE_HIT, trace_context, f"docs:cache:{document_id[:8]} (version={state.version})")
    return DocumentContent(document_id=document_id, content=state.content, version=state.version, permission=permission)


@app.post("/documents/{document_id}/share")
async def share_document_with_user(
    document_id: str,
    body: ShareRequest,
    user_id: UserIdHeader,
    resources: ResourcesDependency,
    trace_context: TraceDependency,
) -> ShareRequest:
    """Document flow, step 4: let the owner grant a permission to another user."""
    store = resources.document_store
    permission = await check_document_permission(document_id, user_id, store, trace_context)
    if permission != Permission.OWNER:
        trace_event(TraceEvent.REJECT, trace_context, f"{user_id} is not the owner")
        raise HTTPException(status_code=403)
    await store.insert_permission(document_id, body)
    trace_event(TraceEvent.WRITE, trace_context, f"document_permissions (user={body.user_id}, {body.permission})")
    return body


@app.get("/documents/{document_id}/permissions")
async def get_sharing_settings(
    document_id: str, user_id: UserIdHeader, resources: ResourcesDependency, trace_context: TraceDependency
) -> list[ShareRequest]:
    """Document flow, step 5: list who has which permission on the document."""
    store = resources.document_store
    await check_document_permission(document_id, user_id, store, trace_context)
    sharing_settings = await store.read_permissions(document_id)
    trace_event(TraceEvent.READ, trace_context, f"document_permissions ({len(sharing_settings)} users)")
    return sharing_settings
