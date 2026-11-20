"""CDN Edge Server / Open Connect Appliance (4.3, 6.2): store_pushed_object, report_edge_status."""

from fastapi import APIRouter, status

from design_netflix import wiring
from design_netflix.models import EdgeStatus, ObjectBatch
from design_netflix.settings import settings
from design_netflix.tracing import TraceEvent, trace_event

router = APIRouter()


@router.put("/cache-batch", status_code=status.HTTP_201_CREATED)
async def store_pushed_object(batch: ObjectBatch, trace: wiring.Trace) -> dict[str, int]:
    """Flow 1, step 1.6: pre-warm edge cache with proactively pushed segments."""
    for item in batch.objects:
        wiring.edge_cache[item.object_key] = item.payload
    wiring.cached_content_ids.add(batch.content_id)
    trace_event(TraceEvent.WRITE, trace, f"edge_cache:{batch.content_id} ({len(batch.objects)} pushed)")
    return {"cached": len(batch.objects)}


@router.get("/edge-status")
async def report_edge_status(trace: wiring.Trace) -> EdgeStatus:
    """Flow 3, step 3.3: report edge region, ISP, load, and cached titles."""
    status_info = EdgeStatus(
        instance_id=settings.instance_id,
        region=settings.edge_region,
        isp=settings.edge_isp,
        active_load=0,
        cached_content_ids=sorted(wiring.cached_content_ids),
    )
    trace_event(TraceEvent.READ, trace, f"edge_status:{status_info.instance_id}")
    return status_info


app = wiring.create_app(router)
