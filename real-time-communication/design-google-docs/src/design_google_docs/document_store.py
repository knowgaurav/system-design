"""Metadata, content, version history, and snapshots (chapter sections 4.1 to 4.3), on SQLite."""

from pathlib import Path
from typing import Self

import aiosqlite

from design_google_docs.models import CommittedOperation, DocumentState, Operation, Permission, ShareRequest

LATEST_VERSION = 2**31 - 1
SCHEMA = """
CREATE TABLE IF NOT EXISTS documents (
    document_id TEXT PRIMARY KEY, title TEXT NOT NULL, owner_id TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS document_permissions (
    document_id TEXT NOT NULL, user_id TEXT NOT NULL, permission TEXT NOT NULL,
    PRIMARY KEY (document_id, user_id));
CREATE TABLE IF NOT EXISTS document_content (
    document_id TEXT PRIMARY KEY, content TEXT NOT NULL, current_version INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS document_versions (
    document_id TEXT NOT NULL, version_number INTEGER NOT NULL, operation TEXT NOT NULL,
    created_by TEXT NOT NULL, created_at TEXT NOT NULL,
    PRIMARY KEY (document_id, version_number));
CREATE TABLE IF NOT EXISTS document_snapshots (
    document_id TEXT NOT NULL, version_number INTEGER NOT NULL, content TEXT NOT NULL,
    PRIMARY KEY (document_id, version_number));
"""


async def create_schema(database_path: Path) -> None:
    async with aiosqlite.connect(database_path) as connection:
        await connection.executescript(SCHEMA)


class DocumentStore:
    def __init__(self, connection: aiosqlite.Connection) -> None:
        self.connection = connection

    @classmethod
    async def open(cls, database_path: Path) -> Self:
        connection = await aiosqlite.connect(database_path)
        return cls(connection)

    async def close(self) -> None:
        await self.connection.close()

    async def insert_document(self, document_id: str, title: str, owner_id: str) -> None:
        await self.connection.execute("INSERT INTO documents VALUES (?, ?, ?)", (document_id, title, owner_id))
        owner_permission = (document_id, owner_id, Permission.OWNER.value)
        await self.connection.execute("INSERT INTO document_permissions VALUES (?, ?, ?)", owner_permission)
        await self.connection.execute("INSERT INTO document_content VALUES (?, '', 0)", (document_id,))
        await self.connection.execute("INSERT INTO document_snapshots VALUES (?, 0, '')", (document_id,))
        await self.connection.commit()

    async def insert_permission(self, document_id: str, share_request: ShareRequest) -> None:
        permission_row = (document_id, share_request.user_id, share_request.permission.value)
        await self.connection.execute("INSERT OR REPLACE INTO document_permissions VALUES (?, ?, ?)", permission_row)
        await self.connection.commit()

    async def read_permission(self, document_id: str, user_id: str) -> Permission | None:
        rows = await self.connection.execute_fetchall(
            "SELECT permission FROM document_permissions WHERE document_id = ? AND user_id = ?",
            (document_id, user_id),
        )
        for row in rows:
            return Permission(row[0])
        return None

    async def read_permissions(self, document_id: str) -> list[ShareRequest]:
        rows = await self.connection.execute_fetchall(
            "SELECT user_id, permission FROM document_permissions WHERE document_id = ?", (document_id,)
        )
        return [ShareRequest(user_id=row[0], permission=Permission(row[1])) for row in rows]

    async def read_document(self, document_id: str) -> DocumentState:
        rows = await self.connection.execute_fetchall(
            "SELECT content, current_version FROM document_content WHERE document_id = ?", (document_id,)
        )
        for row in rows:
            return DocumentState(content=row[0], version=row[1])
        raise KeyError(document_id)

    async def read_versions(
        self, document_id: str, after_version: int, up_to_version: int = LATEST_VERSION
    ) -> list[CommittedOperation]:
        rows = await self.connection.execute_fetchall(
            "SELECT version_number, operation, created_by, created_at FROM document_versions "
            "WHERE document_id = ? AND version_number > ? AND version_number <= ? ORDER BY version_number",
            (document_id, after_version, up_to_version),
        )
        versions: list[CommittedOperation] = []
        for version_number, operation_json, created_by, created_at in rows:
            operation = Operation.model_validate_json(operation_json)
            committed = CommittedOperation(
                document_id=document_id,
                user_id=created_by,
                operation=operation,
                server_version=version_number,
                created_at=created_at,
            )
            versions.append(committed)
        return versions

    async def read_snapshot_at_or_before(self, document_id: str, version: int) -> DocumentState:
        rows = await self.connection.execute_fetchall(
            "SELECT content, version_number FROM document_snapshots "
            "WHERE document_id = ? AND version_number <= ? ORDER BY version_number DESC LIMIT 1",
            (document_id, version),
        )
        for row in rows:
            return DocumentState(content=row[0], version=row[1])
        raise KeyError(document_id)

    async def append_version(self, committed: CommittedOperation, content: str, snapshot_every: int) -> None:
        document_id = committed.document_id
        version = committed.server_version
        await self.connection.execute(
            "UPDATE document_content SET content = ?, current_version = ? WHERE document_id = ?",
            (content, version, document_id),
        )
        version_row = (document_id, version, committed.operation.model_dump_json(), committed.user_id)
        await self.connection.execute(
            "INSERT INTO document_versions VALUES (?, ?, ?, ?, ?)", (*version_row, committed.created_at)
        )
        if version % snapshot_every == 0:
            await self.connection.execute(
                "INSERT INTO document_snapshots VALUES (?, ?, ?)", (document_id, version, content)
            )
        await self.connection.commit()
