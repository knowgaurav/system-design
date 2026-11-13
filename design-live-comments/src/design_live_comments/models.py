"""Comment, history, and wire contracts: API Design and Stream Playback."""

import base64
import binascii

from pydantic import BaseModel, Field

from design_live_comments.tracing import TraceEnvelope


class CommentRequest(BaseModel):
    user_id: str = Field(min_length=1, max_length=100)
    username: str = Field(min_length=1, max_length=100)
    text: str = Field(min_length=1, max_length=500, pattern=r"\S")


class Comment(BaseModel):
    comment_id: str
    stream_id: str
    created_at_ns: int
    offset_ms: int
    user_id: str
    username: str
    text: str


class Cursor(BaseModel):
    stream_id: str
    created_at_ns: int = 0
    comment_id: str = ""
    start_ms: int | None = None
    end_ms: int | None = None

    def encode(self) -> str:
        return base64.urlsafe_b64encode(self.model_dump_json().encode()).decode()

    @classmethod
    def decode(cls, token: str, stream_id: str) -> "Cursor":
        try:
            if len(token) > 2048:
                raise ValueError("cursor too long")
            cursor = cls.model_validate_json(base64.b64decode(token, altchars=b"-_", validate=True))
        except (ValueError, binascii.Error) as error:
            raise ValueError("invalid cursor") from error
        if cursor.stream_id != stream_id or cursor.created_at_ns < 0:
            raise ValueError("cursor belongs to another stream or is invalid")
        return cursor

    @classmethod
    def for_comment(cls, comment: Comment) -> "Cursor":
        return cls(
            stream_id=comment.stream_id,
            created_at_ns=comment.created_at_ns,
            comment_id=comment.comment_id,
        )


class Accepted(BaseModel):
    comment: Comment
    cursor: str


class HistoryPage(BaseModel):
    comments: list[TraceEnvelope[Comment]]
    high_water: str
    next_pagination_token: str | None = None
    next_start_time: float | None = None


class DeliveryBatch(BaseModel):
    comments: list[TraceEnvelope[Comment]]


class ControlEvent(BaseModel):
    reason: str


class GatewayStats(BaseModel):
    instance: str
    region: str
    connections: int = 0
    topics: int = 0
    received: int = 0
    dropped: int = 0
    delivered: int = 0
    frames: int = 0


class Health(BaseModel):
    status: str = "ok"
