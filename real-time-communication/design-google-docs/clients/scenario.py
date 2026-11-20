"""Shared setup for the demos and experiments: traces, documents, and connected editors."""

import uuid
from collections.abc import AsyncGenerator
from contextlib import asynccontextmanager

from documents_client import DocumentsClient
from editor_client import EditorClient

from design_google_docs.models import Permission
from design_google_docs.tracing import TraceContext, configure_tracing, new_trace


def start_trace(scenario_name: str) -> TraceContext:
    configure_tracing(scenario_name, uuid.uuid4().hex[:6])
    return new_trace(sampled=True)


@asynccontextmanager
async def open_documents(user_id: str, trace_context: TraceContext) -> AsyncGenerator[DocumentsClient]:
    documents = DocumentsClient(user_id, trace_context)
    try:
        yield documents
    finally:
        await documents.close()


@asynccontextmanager
async def open_editor(
    documents: DocumentsClient, document_id: str, websocket_server: str, trace_context: TraceContext
) -> AsyncGenerator[EditorClient]:
    editor = EditorClient(documents, document_id, websocket_server, trace_context)
    await editor.connect()
    try:
        yield editor
    finally:
        await editor.disconnect()


async def create_document_with_text(
    owner: DocumentsClient, title: str, text: str, collaborators: dict[str, Permission], trace_context: TraceContext
) -> str:
    document_id = await owner.create_document(title)
    for user_id, permission in collaborators.items():
        await owner.share_document(document_id, user_id, permission)
    async with open_editor(owner, document_id, "1", trace_context) as editor:
        await editor.insert(0, text)
        await editor.wait_for_version(1)
    return document_id
