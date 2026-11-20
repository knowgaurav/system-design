"""Hop-by-hop tracing shared by every service, client, and experiment in this prototype."""

import argparse
import random
import time
import uuid
from contextvars import ContextVar
from dataclasses import dataclass, field
from datetime import UTC, datetime
from enum import StrEnum
from pathlib import Path
from typing import Any, Self, TextIO

import httpx
from pydantic import BaseModel
from pydantic_settings import BaseSettings, SettingsConfigDict
from starlette.datastructures import Headers
from starlette.types import ASGIApp, Message, Receive, Scope, Send

TRACE_ID_HEADER = "x-trace-id"
ORIGIN_TS_HEADER = "x-origin-ts-ns"
SAMPLED_HEADER = "x-trace-sampled"
UNTRACED_PATHS = frozenset({"/health"})

type AttributeValue = str | int | float | bool


class TraceEvent(StrEnum):
    RECV = "RECV"
    SEND = "SEND"
    CALL = "CALL"
    PUBLISH = "PUBLISH"
    CONSUME = "CONSUME"
    ENQUEUE = "ENQUEUE"
    DEQUEUE = "DEQUEUE"
    READ = "READ"
    WRITE = "WRITE"
    CACHE_HIT = "CACHE_HIT"
    CACHE_MISS = "CACHE_MISS"
    DELIVER = "DELIVER"
    LOCK = "LOCK"
    UNLOCK = "UNLOCK"
    RETRY = "RETRY"
    DROP = "DROP"
    REJECT = "REJECT"
    STATE = "STATE"
    ERROR = "ERROR"


class TracingSettings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="TRACE_")

    sample_rate: float = 0.01
    log_dir: Path = Path("logs")


@dataclass(slots=True, frozen=True)
class TraceContext:
    trace_id: str
    origin_ts_ns: int
    sampled: bool
    parent_trace_id: str | None = None


class TraceRecord(BaseModel):
    ts_ns: int
    service: str
    instance: str
    event: str
    trace_id: str
    detail: str
    elapsed_ms: float
    attributes: dict[str, AttributeValue]


class TraceEnvelope[PayloadType: BaseModel](BaseModel):
    trace_id: str
    origin_ts_ns: int
    sampled: bool
    parent_trace_id: str | None = None
    payload: PayloadType

    @classmethod
    def wrap(cls, payload: PayloadType, trace_context: TraceContext) -> Self:
        return cls(
            trace_id=trace_context.trace_id,
            origin_ts_ns=trace_context.origin_ts_ns,
            sampled=trace_context.sampled,
            parent_trace_id=trace_context.parent_trace_id,
            payload=payload,
        )

    def trace_context(self) -> TraceContext:
        return TraceContext(
            trace_id=self.trace_id,
            origin_ts_ns=self.origin_ts_ns,
            sampled=self.sampled,
            parent_trace_id=self.parent_trace_id,
        )


@dataclass(slots=True)
class TracingState:
    settings: TracingSettings = field(default_factory=TracingSettings)
    service_name: str = "unconfigured"
    instance_id: str = "0"
    log_file: TextIO | None = None


tracing_state = TracingState()
current_trace_context: ContextVar[TraceContext | None] = ContextVar(
    "current_trace_context", default=None
)


def configure_tracing(service_name: str, instance_id: str) -> None:
    tracing_state.settings = TracingSettings()
    tracing_state.service_name = service_name
    tracing_state.instance_id = instance_id
    tracing_state.settings.log_dir.mkdir(parents=True, exist_ok=True)
    log_path = tracing_state.settings.log_dir / f"{service_name}_{instance_id}.jsonl"
    tracing_state.log_file = log_path.open("a", encoding="utf-8", buffering=1)


def new_trace(sampled: bool = False, parent: TraceContext | None = None) -> TraceContext:
    is_sampled = sampled or (
        parent.sampled if parent else random.random() < tracing_state.settings.sample_rate
    )
    return TraceContext(
        trace_id=uuid.uuid4().hex[:8],
        origin_ts_ns=time.time_ns(),
        sampled=is_sampled,
        parent_trace_id=parent.trace_id if parent else None,
    )


def format_record(record: TraceRecord) -> str:
    clock_text = (
        datetime.fromtimestamp(record.ts_ns / 1_000_000_000, tz=UTC)
        .astimezone()
        .strftime("%H:%M:%S.%f")[:-3]
    )
    service_label = f"{record.service}#{record.instance}"
    return (
        f"{clock_text}  {service_label:<16}  {record.event:<10} {record.trace_id}  "
        f"{record.detail:<36} +{record.elapsed_ms:.1f}ms"
    )


def trace_event(
    event: TraceEvent | str,
    trace_context: TraceContext,
    detail: str,
    **attributes: AttributeValue,
) -> None:
    if tracing_state.log_file is None:
        raise RuntimeError("configure_tracing() must be called before trace_event()")
    now_ns = time.time_ns()
    if trace_context.parent_trace_id is not None:
        attributes["parent"] = trace_context.parent_trace_id
    record = TraceRecord(
        ts_ns=now_ns,
        service=tracing_state.service_name,
        instance=tracing_state.instance_id,
        event=str(event),
        trace_id=trace_context.trace_id,
        detail=detail,
        elapsed_ms=round((now_ns - trace_context.origin_ts_ns) / 1_000_000, 2),
        attributes=attributes,
    )
    # Synchronous append is deliberate: lines are tiny, and per-process ordering must be preserved.
    tracing_state.log_file.write(record.model_dump_json() + "\n")
    if trace_context.sampled:
        print(format_record(record), flush=True)


def trace_headers(trace_context: TraceContext) -> dict[str, str]:
    return {
        TRACE_ID_HEADER: trace_context.trace_id,
        ORIGIN_TS_HEADER: str(trace_context.origin_ts_ns),
        SAMPLED_HEADER: "1" if trace_context.sampled else "0",
    }


def context_from_headers(headers: Headers) -> TraceContext:
    incoming_trace_id = headers.get(TRACE_ID_HEADER)
    incoming_origin_ts = headers.get(ORIGIN_TS_HEADER)
    forced_sampled = headers.get(SAMPLED_HEADER) == "1"
    if incoming_trace_id is None or incoming_origin_ts is None:
        return new_trace(sampled=forced_sampled)
    return TraceContext(
        trace_id=incoming_trace_id, origin_ts_ns=int(incoming_origin_ts), sampled=forced_sampled
    )


async def traced_request(
    http_client: httpx.AsyncClient,
    method: str,
    url: str,
    trace_context: TraceContext,
    extra_headers: dict[str, str] | None = None,
    **request_options: Any,
) -> httpx.Response:
    trace_event(TraceEvent.CALL, trace_context, f"{method} {url}")
    request_headers = trace_headers(trace_context) | (extra_headers or {})
    return await http_client.request(method, url, headers=request_headers, **request_options)


class TraceMiddleware:
    def __init__(self, app: ASGIApp) -> None:
        self.app = app

    async def __call__(self, scope: Scope, receive: Receive, send: Send) -> None:
        if scope["type"] not in ("http", "websocket") or scope["path"] in UNTRACED_PATHS:
            await self.app(scope, receive, send)
            return
        trace_context = context_from_headers(Headers(scope=scope))
        request_label = f"{scope.get('method', 'WS')} {scope['path']}"
        started_ns = time.perf_counter_ns()
        trace_event(TraceEvent.RECV, trace_context, request_label)

        async def send_with_trace(message: Message) -> None:
            if message["type"] == "http.response.start":
                duration_ms = round((time.perf_counter_ns() - started_ns) / 1_000_000, 2)
                trace_event(
                    TraceEvent.SEND,
                    trace_context,
                    f"{request_label} → {message['status']}",
                    duration_ms=duration_ms,
                )
            await send(message)

        context_token = current_trace_context.set(trace_context)
        try:
            await self.app(scope, receive, send_with_trace)
        finally:
            current_trace_context.reset(context_token)


async def get_trace_context() -> TraceContext:
    trace_context = current_trace_context.get()
    if trace_context is None:
        raise RuntimeError("TraceMiddleware is not installed on this app")
    return trace_context


def load_records(log_dir: Path) -> list[TraceRecord]:
    return [
        TraceRecord.model_validate_json(line)
        for log_path in sorted(log_dir.glob("*.jsonl"))
        for line in log_path.read_text(encoding="utf-8").splitlines()
        if line.strip()
    ]


def print_trace(target_trace_id: str) -> None:
    records = load_records(tracing_state.settings.log_dir)
    child_trace_ids = {
        record.trace_id for record in records if record.attributes.get("parent") == target_trace_id
    }
    wanted_trace_ids = {target_trace_id} | child_trace_ids
    matching_records = sorted(
        (record for record in records if record.trace_id in wanted_trace_ids),
        key=lambda record: record.ts_ns,
    )
    if not matching_records:
        print(f"No events found for trace {target_trace_id} in {tracing_state.settings.log_dir}/")
        return
    for record in matching_records:
        print(format_record(record))


def main() -> None:
    argument_parser = argparse.ArgumentParser(
        description="Print one trace merged across all processes."
    )
    argument_parser.add_argument("trace_id")
    parsed_arguments = argument_parser.parse_args()
    print_trace(parsed_arguments.trace_id)


if __name__ == "__main__":
    main()
