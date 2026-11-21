"""Atomic file/version/reference publication and commit-ordered change positions."""

from operator import attrgetter
from uuid import UUID

from design_google_drive.models import CompleteUpload, FileVersion
from design_google_drive.wiring import DatabaseConnection


async def insert_file_version(
    database: DatabaseConnection,
    upload: CompleteUpload,
    version: FileVersion,
) -> None:
    file = upload.file
    await database.execute(
        "INSERT INTO file_versions(version_id,file_id,version_number,size,checksum,created_by) "
        "VALUES ($1,$2,$3,$4,$5,$6)",
        version.version_id,
        version.file_id,
        version.version_number,
        file.file_size,
        file.checksum,
        file.user_id,
    )


async def insert_version_blocks(
    database: DatabaseConnection, upload: CompleteUpload, version_id: UUID
) -> None:
    counted_hashes: set[str] = set()
    for block in sorted(upload.blocks, key=attrgetter("block_hash")):
        if block.block_hash not in counted_hashes:
            await database.execute(
                "INSERT INTO blocks(block_hash,storage_path,size,reference_count) "
                "VALUES ($1,$2,$3,1) ON CONFLICT (block_hash) DO UPDATE "
                "SET reference_count=blocks.reference_count+1",
                block.block_hash,
                f"/blocks/{block.block_hash}",
                block.size,
            )
            counted_hashes.add(block.block_hash)
        await database.execute(
            "INSERT INTO version_blocks VALUES ($1,$2,$3)",
            version_id,
            block.block_order,
            block.block_hash,
        )


async def insert_file_change(
    database: DatabaseConnection,
    upload: CompleteUpload,
    version: FileVersion,
    trace_id: str,
) -> int:
    file = upload.file
    position: int = await database.fetchval(
        "UPDATE change_positions SET position=position+1 WHERE user_id=$1 RETURNING position",
        file.user_id,
    )
    await database.execute(
        "INSERT INTO change_log(user_id,position,file_id,version_id,path,change_type,trace_id) "
        "VALUES ($1,$2,$3,$4,$5,CASE WHEN $7::int=1 THEN 'created' ELSE 'modified' END,$6)",
        file.user_id,
        position,
        version.file_id,
        version.version_id,
        f"/{file.file_name}",
        trace_id,
        version.version_number,
    )
    return position
