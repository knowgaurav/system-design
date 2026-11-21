"""Atomic file/version/reference publication and commit-ordered change positions."""

from uuid import UUID

from design_google_drive.models import CompleteUpload
from design_google_drive.wiring import DatabaseConnection


async def insert_file_version(
    database: DatabaseConnection,
    upload: CompleteUpload,
    file_id: UUID,
    version_id: UUID,
) -> None:
    file = upload.session.file
    await database.execute(
        "INSERT INTO files(file_id,name,user_id,parent_id,size,checksum,latest_version) "
        "VALUES ($1,$2,$3,$4,$5,$6,1)",
        file_id,
        file.file_name,
        file.user_id,
        file.parent_folder_id,
        file.file_size,
        file.checksum,
    )
    await database.execute(
        "INSERT INTO file_versions(version_id,file_id,version_number,size,checksum,created_by) "
        "VALUES ($1,$2,1,$3,$4,$5)",
        version_id,
        file_id,
        file.file_size,
        file.checksum,
        file.user_id,
    )


async def insert_version_blocks(
    database: DatabaseConnection, upload: CompleteUpload, version_id: UUID
) -> None:
    counted_hashes: set[str] = set()
    for block in upload.blocks:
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
    file_id: UUID,
    version_id: UUID,
    trace_id: str,
) -> int:
    file = upload.session.file
    position: int = await database.fetchval(
        "UPDATE change_positions SET position=position+1 WHERE user_id=$1 RETURNING position",
        file.user_id,
    )
    await database.execute(
        "INSERT INTO change_log(user_id,position,file_id,version_id,path,change_type,trace_id) "
        "VALUES ($1,$2,$3,$4,$5,'created',$6)",
        file.user_id,
        position,
        file_id,
        version_id,
        f"/{file.file_name}",
        trace_id,
    )
    return position
