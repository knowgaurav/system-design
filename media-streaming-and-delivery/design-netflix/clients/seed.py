"""Seed deterministic demo accounts, profiles, catalog titles, and viewing history into netflix.db."""

import asyncio
import sqlite3

import aiosqlite

from design_netflix.models import ContentMetadata, ContentStatus, SubscriptionTier
from design_netflix.store import SCHEMA

SEED_USERS = (
    ("user_basic", SubscriptionTier.BASIC.value, "us-east"),
    ("user_standard", SubscriptionTier.STANDARD.value, "us-east"),
    ("user_premium", SubscriptionTier.PREMIUM.value, "us-west"),
    ("user_eu", SubscriptionTier.STANDARD.value, "eu-west"),
)
SEED_PROFILES = (
    ("profile_bob", "user_basic", "Bob", 0),
    ("profile_alice", "user_standard", "Alice", 0),
    ("profile_kid", "user_standard", "Leo (Kids)", 1),
    ("profile_claire", "user_premium", "Claire", 0),
    ("profile_eu", "user_eu", "Marie", 0),
)
SEED_TITLES = (
    ("inception", "Inception", "Sci-Fi", "PG-13", ["us-east", "us-west", "eu-west"], 950),
    ("interstellar", "Interstellar", "Sci-Fi", "PG-13", ["us-east", "us-west"], 910),
    ("dark_knight", "The Dark Knight", "Action", "PG-13", ["us-east", "us-west", "eu-west"], 980),
    ("breaking_bad", "Breaking Bad", "Drama", "TV-MA", ["us-east", "us-west"], 970),
    ("narcos", "Narcos", "Drama", "TV-MA", ["us-east", "us-west"], 860),
    ("finding_nemo", "Finding Nemo", "Family", "G", ["us-east", "us-west", "eu-west"], 890),
)
SEED_HISTORY = (
    ("profile_alice", "inception", 1_700_000_200, 32, 1),
    ("profile_alice", "dark_knight", 1_700_000_100, 16, 0),
)


async def seed_database() -> None:
    async with aiosqlite.connect("netflix.db", timeout=30.0) as database:
        await database.execute("PRAGMA busy_timeout=30000")
        await database.executescript(SCHEMA)
        await database.executemany("INSERT OR IGNORE INTO users VALUES (?, ?, ?)", SEED_USERS)
        await database.executemany("INSERT OR IGNORE INTO profiles VALUES (?, ?, ?, ?)", SEED_PROFILES)
        for content_id, title, genre, rating, regions, popularity in SEED_TITLES:
            item = ContentMetadata(
                content_id=content_id,
                title=title,
                genre=genre,
                duration_seconds=32,
                maturity_rating=rating,
                available_regions=regions,
                status=ContentStatus.READY,
                manifest_url=f"/content/encoded/{content_id}/manifest.mpd",
                popularity=popularity,
            )
            await database.execute("INSERT OR IGNORE INTO content VALUES (?, ?)", (content_id, item.model_dump_json()))
        await database.executemany("INSERT OR IGNORE INTO viewing_history VALUES (?, ?, ?, ?, ?)", SEED_HISTORY)
        await database.commit()


if __name__ == "__main__":
    try:
        asyncio.run(seed_database())
    except sqlite3.OperationalError as error:
        raise SystemExit(f"Failed seeding netflix.db: {error}") from error
