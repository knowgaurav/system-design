"""Inspect actual persisted comments without starting another database service."""

import argparse
import sqlite3
from pathlib import Path

from design_live_comments.models import Comment
from design_live_comments.tracing import TraceEnvelope


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--stream-id")
    parser.add_argument("--limit", type=int, default=10)
    arguments = parser.parse_args()
    database = Path("prototype.db").resolve()
    if not database.exists():
        parser.error("prototype.db does not exist; run make demo first")
    with sqlite3.connect(database.as_uri() + "?mode=ro", uri=True) as connection:
        count = connection.execute("SELECT COUNT(*) FROM comments").fetchone()[0]
        rows = connection.execute(
            "SELECT envelope FROM comments WHERE (? IS NULL OR stream_id=?) "
            "ORDER BY created_at_ns DESC,comment_id DESC LIMIT ?",
            (arguments.stream_id, arguments.stream_id, max(1, min(50, arguments.limit))),
        ).fetchall()
    print(f"{database.name}: {count} total persisted comments")
    print(f"{'stream':<28} {'comment':<10} {'offset ms':>10} {'trace':<10} text")
    for row in rows:
        envelope = TraceEnvelope[Comment].model_validate_json(row[0])
        comment = envelope.payload
        print(
            f"{comment.stream_id:<28} {comment.comment_id[:8]:<10} {comment.offset_ms:>10} "
            f"{envelope.trace_id:<10} {comment.text}"
        )


if __name__ == "__main__":
    main()
