"""Origin Storage (4.1, 4.3): put_storage_object, put_storage_batch, get_storage_object."""

import asyncio

from fastapi import APIRouter, HTTPException, status

from design_netflix import store, wiring
from design_netflix.models import ObjectBatch, StorageObject
from design_netflix.settings import settings
from design_netflix.tracing import TraceEvent, trace_event

router = APIRouter()


@router.put("/objects/{object_key:path}", status_code=status.HTTP_201_CREATED)
async def put_storage_object(object_key: str, item: StorageObject, trace: wiring.Trace) -> StorageObject:
    """Flow 1, step 1.1: persist one raw or encoded object in origin storage."""
    await store.put_origin_object(wiring.database, StorageObject(object_key=object_key, payload=item.payload))
    trace_event(TraceEvent.WRITE, trace, f"origin:{object_key} ({len(item.payload)}B)")
    return item


@router.put("/objects-batch", status_code=status.HTTP_201_CREATED)
async def put_storage_batch(batch: ObjectBatch, trace: wiring.Trace) -> dict[str, int]:
    """Flow 1, step 1.6: persist encoded manifest and segments in origin storage."""
    for item in batch.objects:
        await store.put_origin_object(wiring.database, item)
    trace_event(TraceEvent.WRITE, trace, f"origin:{batch.content_id} ({len(batch.objects)} objects)")
    return {"stored": len(batch.objects)}


@router.get("/objects/{object_key:path}")
async def get_storage_object(object_key: str, trace: wiring.Trace) -> StorageObject:
    """Flow 1 step 1.3 & Flow 3 step 3.5: read object with simulated origin latency."""
    if object_key.startswith("encoded/"):
        await asyncio.sleep(settings.origin_latency_ms / 1000)
    item = await store.get_origin_object(wiring.database, object_key)
    if item is None:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Missing {object_key}")
    trace_event(TraceEvent.READ, trace, f"origin:{object_key} ({len(item.payload)}B)")
    return item


app = wiring.create_app(router)
