"""Pydantic payloads that cross network boundaries."""

from datetime import date, datetime
from enum import StrEnum

from pydantic import BaseModel


class SwipeAction(StrEnum):
    LIKE = "like"
    PASS = "pass"


class MessageStatus(StrEnum):
    DELIVERED = "delivered"
    SENT = "sent"


class AgeRange(BaseModel):
    min: int
    max: int


class Preferences(BaseModel):
    age_range: AgeRange
    gender_preference: list[str]
    max_distance_km: int


class ProfileUpsert(BaseModel):
    name: str
    bio: str = ""
    photos: list[str]
    birth_date: date
    gender: str
    latitude: float
    longitude: float
    preferences: Preferences


class ProfileRecord(BaseModel):
    user_id: str
    name: str
    bio: str
    photos: list[str]
    birth_date: date
    gender: str
    preferences: Preferences
    last_active: datetime


class ProfileResponse(BaseModel):
    user_id: str
    profile: ProfileRecord
    updated_at: datetime


class ProfileCard(BaseModel):
    user_id: str
    name: str
    age: int
    bio: str
    photos: list[str]
    distance_km: float


class RecommendationsResponse(BaseModel):
    profiles: list[ProfileCard]
    remaining_count: int
    cache_hit: bool = False


class SwipeRequest(BaseModel):
    user_id: str
    target_user_id: str
    action: SwipeAction
    match_mode: str = "atomic"


class MatchRecord(BaseModel):
    match_id: str
    user_id_1: str
    user_id_2: str
    status: str = "active"
    created_at: datetime


class SwipeResponse(BaseModel):
    swipe_id: str
    action: SwipeAction
    is_match: bool
    match: MatchRecord | None = None


class RealtimeEvent(BaseModel):
    event_type: str
    target_user_id: str
    match_id: str
    sender_id: str
    detail: str
    trace_id: str = ""
    origin_ts_ns: int = 0


class NotificationResult(BaseModel):
    target_user_id: str
    channel: str


class MessageRequest(BaseModel):
    sender_id: str
    content: str


class ChatMessage(BaseModel):
    message_id: str
    match_id: str
    sender_id: str
    content: str
    created_at: datetime
    status: MessageStatus = MessageStatus.SENT
