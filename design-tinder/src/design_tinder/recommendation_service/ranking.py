"""Pure preference matching and candidate scoring helpers for Recommendation Service."""

from datetime import UTC, date, datetime

from design_tinder.models import ProfileRecord


def compute_age(birth_date: date) -> int:
    """Compute whole years between birth_date and today."""
    today = datetime.now(UTC).date()
    return today.year - birth_date.year - ((today.month, today.day) < (birth_date.month, birth_date.day))


def matches_mutually(requester: ProfileRecord, candidate: ProfileRecord) -> bool:
    """Verify both users satisfy each other's age and gender preferences."""
    req_age = compute_age(requester.birth_date)
    cand_age = compute_age(candidate.birth_date)
    req_ok = candidate.gender in requester.preferences.gender_preference and (
        requester.preferences.age_range.min <= cand_age <= requester.preferences.age_range.max
    )
    cand_ok = requester.gender in candidate.preferences.gender_preference and (
        candidate.preferences.age_range.min <= req_age <= candidate.preferences.age_range.max
    )
    return req_ok and cand_ok


def score_candidate_profile(profile: ProfileRecord) -> float:
    """Rank candidates by profile completeness (bio + photos) and recent activity."""
    completeness = len(profile.photos) * 10.0 + (15.0 if profile.bio else 0.0)
    recency_hours = max(0.0, (datetime.now(UTC) - profile.last_active).total_seconds() / 3600.0)
    return completeness + max(0.0, 48.0 - recency_hours)
