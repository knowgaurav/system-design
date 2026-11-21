"""Metadata lookups and current-file updates; historical versions stay immutable."""

from uuid import UUID

from design_google_drive.models import BlockReference, FileVersion, UploadRequest
from design_google_drive.wiring import DatabaseConnection, DatabasePool


async def read_current_version(database: DatabaseConnection, file_id: UUID) -> int:
    latest: int | None = await database.fetchval(
        "SELECT latest_version FROM files WHERE file_id=$1 FOR UPDATE", file_id
    )
    return latest or 0


async def write_current_file(
    database: DatabaseConnection, file: UploadRequest, version: FileVersion
) -> None:
    await database.execute(
        "INSERT INTO files(file_id,name,user_id,parent_id,size,checksum,latest_version) "
        "VALUES ($1,$2,$3,$4,$5,$6,$7) ON CONFLICT (file_id) DO UPDATE SET "
        "size=EXCLUDED.size,checksum=EXCLUDED.checksum,"
        "latest_version=EXCLUDED.latest_version,updated_at=now()",
        version.file_id,
        file.file_name,
        file.user_id,
        file.parent_folder_id,
        file.file_size,
        file.checksum,
        version.version_number,
    )


async def fetch_file_version(
    database: DatabasePool, file_id: UUID, version_number: int | None
) -> FileVersion | None:
    record = await database.fetchrow(
        "SELECT file_id,version_id,version_number,name AS file_name,"
        "file_versions.size AS file_size,file_versions.checksum "
        "FROM files JOIN file_versions USING(file_id) WHERE file_id=$1 "
        "AND version_number=COALESCE($2,latest_version)",
        file_id,
        version_number,
    )
    if record is None:
        return None
    return FileVersion.model_validate(dict(record))


async def fetch_version_blocks(
    database: DatabasePool, version_id: UUID
) -> list[BlockReference]:
    records = await database.fetch(
        "SELECT block_order,block_hash,size FROM version_blocks JOIN blocks USING(block_hash) "
        "WHERE version_id=$1 ORDER BY block_order",
        version_id,
    )
    return [BlockReference.model_validate(dict(record)) for record in records]
