"""Pydantic payloads that cross network boundaries."""

from datetime import date, datetime

from pydantic import BaseModel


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
