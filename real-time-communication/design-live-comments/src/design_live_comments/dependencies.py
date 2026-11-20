"""Typed resources for the comment service."""

import asyncio
from dataclasses import dataclass
from typing import cast

from fastapi import Request
from redis.asyncio import Redis

from design_live_comments.storage import CommentStore


@dataclass(slots=True, frozen=True)
class CommentResources:
    store: CommentStore
    broker: Redis
    write_lock: asyncio.Lock


def get_comment_resources(request: Request) -> CommentResources:
    return cast(CommentResources, request.app.state.resources)
