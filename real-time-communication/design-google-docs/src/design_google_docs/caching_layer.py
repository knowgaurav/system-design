"""Caching Layer (chapter section 3.5) and collaboration session records (section 4.4), on Redis."""

from typing import cast

from redis.asyncio import Redis

from design_google_docs.models import DocumentState, SessionRecord


class CachingLayer:
    def __init__(self, redis_client: Redis) -> None:
        self.redis_client = redis_client

    async def read_cached_document(self, document_id: str) -> DocumentState | None:
        cached_json = cast(str | None, await self.redis_client.get(f"docs:cache:{document_id}"))
        if cached_json is None:
            return None
        return DocumentState.model_validate_json(cached_json)

    async def write_cached_document(self, document_id: str, state: DocumentState) -> None:
        await self.redis_client.set(f"docs:cache:{document_id}", state.model_dump_json())

    async def write_session_record(self, record: SessionRecord, ttl_seconds: int) -> str:
        session_key = f"docs:session:{record.document_id}:{record.user_id}"
        await self.redis_client.set(session_key, record.model_dump_json(), ex=ttl_seconds)
        return session_key
