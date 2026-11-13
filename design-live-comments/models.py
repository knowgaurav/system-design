"""The same comment travels through storage, brokers, gateways, and playback."""

from dataclasses import asdict, dataclass
from typing import Any, Dict


@dataclass(frozen=True)
class Comment:
    comment_id: int
    stream_id: str
    user_id: str
    username: str
    comment_text: str
    created_at_ms: int
    offset_ms: int
    client_message_id: str

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)
