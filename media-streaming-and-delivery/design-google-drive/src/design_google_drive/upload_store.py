"""Upload-session and numbered-chunk access patterns in PostgreSQL."""

from uuid import UUID

from design_google_drive.models import BlockReference, UploadSession
from design_google_drive.wiring import DatabasePool


async def insert_upload_session(database: DatabasePool, session: UploadSession) -> None:
    await database.execute(
        "INSERT INTO upload_sessions VALUES ($1, $2::jsonb)",
        session.upload_id,
        session.model_dump_json(),
    )


async def read_upload_session(database: DatabasePool, upload_id: UUID) -> UploadSession:
    payload = await database.fetchval(
        "SELECT payload FROM upload_sessions WHERE upload_id=$1", upload_id
    )
    return UploadSession.model_validate_json(payload)


async def upsert_received_chunk(
    database: DatabasePool, upload_id: UUID, block: BlockReference
) -> None:
    await database.execute(
        "INSERT INTO upload_chunks VALUES ($1,$2,$3,$4) "
        "ON CONFLICT (upload_id,chunk_number) DO UPDATE "
        "SET block_hash=EXCLUDED.block_hash, size=EXCLUDED.size",
        upload_id,
        block.block_order,
        block.block_hash,
        block.size,
    )


async def read_received_chunks(
    database: DatabasePool, upload_id: UUID
) -> list[BlockReference]:
    records = await database.fetch(
        "SELECT chunk_number AS block_order,block_hash,size FROM upload_chunks "
        "WHERE upload_id=$1 ORDER BY chunk_number",
        upload_id,
    )
    return [BlockReference.model_validate(dict(record)) for record in records]
