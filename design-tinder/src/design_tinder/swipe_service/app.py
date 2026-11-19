"""Swipe Service: Flow 3 — Swiping and Match Detection (chapter sections 3.3, 4.3, 6.2).

Flow 3 steps (Swipe Service):
1. submit_swipe        accept a like or pass action and run the match pipeline
2. record_swipe_action persist the swipe in Swipes DB and mark already_swiped in Redis
3. detect_mutual_like  atomically check for a reverse like or store a pending like in Redis
4. create_match_record insert a canonical match row into the Matches table
5. notify_matched_users trigger real-time match notifications for both users
"""

from fastapi import APIRouter, status

from design_tinder.models import MatchRecord, RealtimeEvent, SwipeAction, SwipeRequest, SwipeResponse
from design_tinder.tracing import TraceContext, TraceEvent, trace_event, traced_request
from design_tinder.wiring import ResourcesDependency, ServiceResources, TraceDependency, create_service_app

router = APIRouter()


@router.post("/swipes", status_code=status.HTTP_201_CREATED)
async def submit_swipe(
    swipe: SwipeRequest, resources: ResourcesDependency, trace_context: TraceDependency
) -> SwipeResponse:
    """Flow 3, step 1: accept a like or pass action and run the match pipeline."""
    swipe_id = await record_swipe_action(swipe, resources, trace_context)
    if swipe.action != SwipeAction.LIKE:
        return SwipeResponse(swipe_id=swipe_id, action=swipe.action, is_match=False)
    is_match = await detect_mutual_like(swipe, resources, trace_context)
    if not is_match:
        return SwipeResponse(swipe_id=swipe_id, action=swipe.action, is_match=False)
    match = await create_match_record(swipe, resources, trace_context)
    await notify_matched_users(match, swipe.user_id, resources, trace_context)
    return SwipeResponse(swipe_id=swipe_id, action=swipe.action, is_match=True, match=match)


async def record_swipe_action(swipe: SwipeRequest, resources: ServiceResources, trace_context: TraceContext) -> str:
    """Flow 3, step 2: persist the swipe in Swipes DB and mark already_swiped in Redis."""
    swipe_id = await resources.activity_store.record_swipe(swipe.user_id, swipe.target_user_id, swipe.action)
    await resources.realtime_broker.mark_swiped(swipe.user_id, swipe.target_user_id)
    trace_event(TraceEvent.WRITE, trace_context, f"swipes ({swipe.user_id}->{swipe.target_user_id} {swipe.action})")
    return swipe_id


async def detect_mutual_like(swipe: SwipeRequest, resources: ServiceResources, trace_context: TraceContext) -> bool:
    """Flow 3, step 3: atomically check for a reverse like or store a pending like."""
    if swipe.match_mode == "db":
        matched = await resources.activity_store.has_reverse_like(swipe.user_id, swipe.target_user_id)
        trace_event(TraceEvent.READ, trace_context, f"db reverse-like check (match={matched})")
        return matched
    if swipe.match_mode == "naive":
        matched = await resources.realtime_broker.check_or_store_like_naive(swipe.user_id, swipe.target_user_id)
        trace_event(TraceEvent.WRITE, trace_context, f"naive liked_by check (match={matched})")
        return matched
    matched = await resources.realtime_broker.check_or_store_like_atomic(swipe.user_id, swipe.target_user_id)
    trace_event(TraceEvent.LOCK, trace_context, f"atomic lua liked_by (match={matched})")
    return matched


async def create_match_record(
    swipe: SwipeRequest, resources: ServiceResources, trace_context: TraceContext
) -> MatchRecord:
    """Flow 3, step 4: insert a canonical match row into the Matches table."""
    match = await resources.activity_store.create_match(swipe.user_id, swipe.target_user_id)
    trace_event(TraceEvent.WRITE, trace_context, f"matches ({match.match_id}: {match.user_id_1}+{match.user_id_2})")
    return match


async def notify_matched_users(
    match: MatchRecord, swiper_id: str, resources: ServiceResources, trace_context: TraceContext
) -> None:
    """Flow 3, step 5: send match notifications for both matched users via Notification Service."""
    notify_url = f"{resources.settings.notification_service_url}/notifications"
    for target_user_id in (match.user_id_1, match.user_id_2):
        event = RealtimeEvent(
            event_type="match_created",
            target_user_id=target_user_id,
            match_id=match.match_id,
            sender_id=swiper_id,
            detail=f"It's a Match! ({match.user_id_1} & {match.user_id_2})",
        )
        response = await traced_request(
            resources.http_client, "POST", notify_url, trace_context, json=event.model_dump()
        )
        response.raise_for_status()


app = create_service_app("swipe_service", router)
