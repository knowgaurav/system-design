"""Payloads that cross a network boundary (chapter sections 3, 4.4, 5)."""

from enum import StrEnum

from pydantic import BaseModel


class Permission(StrEnum):
    OWNER = "owner"
    EDITOR = "editor"
    COMMENTER = "commenter"
    VIEWER = "viewer"


class OperationType(StrEnum):
    INSERT = "insert"
    DELETE = "delete"
    REPLACE_ALL = "replace_all"
    NOOP = "noop"


class Operation(BaseModel):
    type: OperationType
    position: int = 0
    content: str = ""


class DocumentState(BaseModel):
    content: str
    version: int


class CommittedOperation(BaseModel):
    document_id: str
    user_id: str
    operation: Operation
    server_version: int
    created_at: str


class EditCommand(BaseModel):
    document_id: str
    user_id: str
    operation: Operation
    client_version: int


class ClientAction(StrEnum):
    EDIT = "edit"
    CURSOR_UPDATE = "cursor_update"


class ClientMessage(BaseModel):
    action: ClientAction
    operation: Operation = Operation(type=OperationType.NOOP)
    client_version: int = 0
    cursor_position: int = 0


class DocumentContent(BaseModel):
    document_id: str
    content: str
    version: int
    permission: Permission


class ServerAction(StrEnum):
    STATE = "state"
    EDIT_BROADCAST = "edit_broadcast"
    CURSOR_BROADCAST = "cursor_broadcast"
    REJECTED = "rejected"


class ServerEvent(BaseModel):
    action: ServerAction
    document_content: DocumentContent | None = None
    committed: CommittedOperation | None = None
    user_id: str = ""
    cursor_position: int = 0
    reason: str = ""


class SessionRecord(BaseModel):
    document_id: str
    user_id: str
    cursor_position: int
    permission: Permission


class CreateDocument(BaseModel):
    title: str


class CreatedDocument(BaseModel):
    document_id: str


class ShareRequest(BaseModel):
    user_id: str
    permission: Permission


class RestoreRequest(BaseModel):
    version: int


class Queued(BaseModel):
    queue_name: str


class ReconstructedVersion(BaseModel):
    content: str
    version: int
    snapshot_version: int
    replayed_operations: int
