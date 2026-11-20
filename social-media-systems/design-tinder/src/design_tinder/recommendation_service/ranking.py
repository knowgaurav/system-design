"""Pure preference matching and candidate scoring helpers for Recommendation Service."""

from datetime import UTC, date, datetime

from design_tinder.models import ProfileCard, ProfileRecord


def compute_age(birth_date: date) -> int:
    today = datetime.now(UTC).date()
    return today.year - birth_date.year - ((today.month, today.day) < (birth_date.month, birth_date.day))


def matches_mutually(requester: ProfileRecord, candidate: ProfileRecord) -> bool:
    req_age = compute_age(requester.birth_date)
    cand_age = compute_age(candidate.birth_date)
    req_prefs = requester.preferences
    cand_prefs = candidate.preferences
    req_ok = (
        candidate.gender in req_prefs.gender_preference
        and req_prefs.age_range.min <= cand_age <= req_prefs.age_range.max
    )
    cand_ok = (
        requester.gender in cand_prefs.gender_preference
        and cand_prefs.age_range.min <= req_age <= cand_prefs.age_range.max
    )
    return req_ok and cand_ok


def score_candidate_profile(profile: ProfileRecord) -> float:
    completeness = len(profile.photos) * 10.0 + (15.0 if profile.bio else 0.0)
    recency_hours = max(0.0, (datetime.now(UTC) - profile.last_active).total_seconds() / 3600.0)
    return completeness + max(0.0, 48.0 - recency_hours)


def build_ranked_cards(
    requester: ProfileRecord, nearby: list[tuple[str, float]], profiles: dict[str, ProfileRecord], limit: int
) -> list[ProfileCard]:
    distance_by_id = dict(nearby)
    matched = [profile for profile in profiles.values() if matches_mutually(requester, profile)]
    matched.sort(key=score_candidate_profile, reverse=True)
    cards: list[ProfileCard] = []
    for profile in matched[:limit]:
        card = ProfileCard(
            user_id=profile.user_id,
            name=profile.name,
            age=compute_age(profile.birth_date),
            bio=profile.bio,
            photos=profile.photos,
            distance_km=distance_by_id[profile.user_id],
        )
        cards.append(card)
    return cards
