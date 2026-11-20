"""REST helper for the Document Service (chapter section 5), shared by the demos and experiments."""

import httpx
from pydantic import TypeAdapter

from design_google_docs.models import (
    CommittedOperation,
    CreatedDocument,
    DocumentContent,
    Permission,
    ReconstructedVersion,
    ShareRequest,
)
from design_google_docs.tracing import TraceContext, traced_request

DOCUMENT_SERVICE_URL = "http://127.0.0.1:8000"
COMMITTED_OPERATIONS = TypeAdapter(list[CommittedOperation])


class DocumentsClient:
    def __init__(self, user_id: str, trace_context: TraceContext) -> None:
        self.user_id = user_id
        self.trace_context = trace_context
        self.http_client = httpx.AsyncClient(base_url=DOCUMENT_SERVICE_URL, timeout=10)

    async def close(self) -> None:
        await self.http_client.aclose()

    async def request(self, method: str, path: str, **options: object) -> httpx.Response:
        headers = {"x-user-id": self.user_id}
        response = await traced_request(self.http_client, method, path, self.trace_context, headers, **options)
        response.raise_for_status()
        return response

    async def create_document(self, title: str) -> str:
        response = await self.request("POST", "/documents", json={"title": title})
        return CreatedDocument.model_validate(response.json()).document_id

    async def share_document(self, document_id: str, user_id: str, permission: Permission) -> None:
        share_request = ShareRequest(user_id=user_id, permission=permission)
        await self.request("POST", f"/documents/{document_id}/share", json=share_request.model_dump(mode="json"))

    async def read_content(self, document_id: str) -> DocumentContent:
        response = await self.request("GET", f"/documents/{document_id}/content")
        return DocumentContent.model_validate(response.json())

    async def list_versions(self, document_id: str, after_version: int) -> list[CommittedOperation]:
        response = await self.request("GET", f"/documents/{document_id}/versions?after_version={after_version}")
        return COMMITTED_OPERATIONS.validate_python(response.json())

    async def view_version(self, document_id: str, version: int, use_snapshots: bool = True) -> ReconstructedVersion:
        flag = "true" if use_snapshots else "false"
        response = await self.request("GET", f"/documents/{document_id}/versions/{version}?use_snapshots={flag}")
        return ReconstructedVersion.model_validate(response.json())

    async def restore_version(self, document_id: str, version: int) -> None:
        await self.request("POST", f"/documents/{document_id}/restore", json={"version": version})
