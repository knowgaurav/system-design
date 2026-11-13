# Coding Conventions

These apply to every file in every prototype. `make check` enforces most of them; run it and fix everything before each STOP.

## Naming

- `snake_case` for functions, variables, modules, and packages. `PascalCase` for classes. `UPPER_SNAKE_CASE` for module-level constants.
- No short or vague names: never `x`, `i`, `temp`, `data`, `res`, `msg`, `obj`, `val`. Loop variables name the thing (`for comment in comments`, `for node_index in range(node_count)`). The only allowed short name is `_` for a discarded value.
- Names carry intent so comments aren't needed: `publish_to_stream_topic`, not `send`.

## Comments and docstrings

- No comments or docstrings inside functions, methods, or classes.
- Each service module may start with a one-line module docstring naming the chapter section it implements, e.g. `"""Connection Gateway: chapter section 4.2."""`.
- A comment is allowed above a function or block only to flag something specific and important that the code can't express, e.g. `# Pub/Sub does not buffer for disconnected subscribers; missed messages are replayed from the DB.` Never restate what the code does.

## Types

- Type hints on every parameter and return value, including `-> None`.
- Modern syntax only: `list[str]`, `dict[str, int]`, `X | None`, PEP 695 `type` aliases (`type StreamId = str`), `typing.Self`. Never `List`, `Dict`, `Optional`, `Union`, or `TypeAlias`.
- Every payload that crosses a network boundary (HTTP body, broker message, queue job, SSE/WebSocket event) is a Pydantic v2 model. In-process value objects use `@dataclass(slots=True, frozen=True)`.
- Use `enum.StrEnum` for fixed vocabularies.
- Use `Annotated[..., Depends(...)]` for FastAPI dependencies.
- Pyright runs in `strict` mode. No `# type: ignore` without a specific reason comment above it.

## Current APIs only

| Use | Never |
|---|---|
| FastAPI `lifespan` async context manager | `@app.on_event` |
| Pydantic `model_dump`, `model_validate`, `model_config = ConfigDict(...)`, `field_validator` | `.dict()`, `.parse_obj()`, `class Config`, `@validator` |
| `pydantic-settings` `BaseSettings` for env config | reading `os.environ` scattered through code |
| `redis.asyncio` | `aioredis` |
| `asyncio.TaskGroup`, `asyncio.timeout` | bare `asyncio.gather` for structured work, `asyncio.wait_for` |
| `datetime.now(UTC)` | `datetime.utcnow()` |
| `pathlib.Path` | `os.path` |
| `time.perf_counter_ns()` for local durations, `time.time_ns()` for cross-process timestamps | `time.time()` floats for latency |

If a library's installed version (`uv pip show <pkg>`) offers a newer idiom than this table, use the newer one.

## Async and structure

- All I/O is async. No blocking calls (`time.sleep`, sync DB or HTTP clients) inside async code; use `asyncio.sleep` and async clients.
- Create shared resources (store clients, broker connections, HTTP clients) in `lifespan`, close them there, and expose them through typed dependencies.
- One service per package: `src/<slug_pkg>/<service_name>/app.py`. Shared models go in `src/<slug_pkg>/models.py`. Config goes in `src/<slug_pkg>/settings.py`. Shared FastAPI dependencies go in `src/<slug_pkg>/dependencies.py`.
- Functions stay small and single-purpose. If a function needs a comment to explain its steps, split it.

## Errors

- Let unexpected errors raise. No bare `except` or `except Exception` that swallows errors.
- Catch specific exceptions only where the design's behavior depends on it (e.g., reconnecting after a dropped connection, rejecting a duplicate booking), and log that path through tracing.

## Output

- Services never `print`. All service output goes through `tracing.py`.
- Clients and experiments may print final summary tables.

## Tooling

- `uv` for dependencies and running. Python 3.13.
- `ruff check` and `ruff format` for lint and formatting, `pyright` for types.
- `make check` runs all three. It must pass before every STOP.

## Style reference

This shows style only; it is not tied to any particular problem.

```python
"""Job API: chapter section 3.1."""

from typing import Annotated

from fastapi import APIRouter, Depends, status
from redis.asyncio import Redis

from job_scheduler.dependencies import get_redis_client
from job_scheduler.models import JobAccepted, JobRequest
from job_scheduler.tracing import TraceContext, TraceEnvelope, TraceEvent, get_trace_context, trace_event

router = APIRouter()


@router.post("/v1/jobs", status_code=status.HTTP_202_ACCEPTED)
async def enqueue_job(
    job_request: JobRequest,
    redis_client: Annotated[Redis, Depends(get_redis_client)],
    trace_context: Annotated[TraceContext, Depends(get_trace_context)],
) -> JobAccepted:
    queue_name = f"jobs:{job_request.priority}"
    job_envelope = TraceEnvelope[JobRequest].wrap(job_request, trace_context)
    await redis_client.xadd(queue_name, {"envelope": job_envelope.model_dump_json()})
    trace_event(TraceEvent.ENQUEUE, trace_context, queue_name)
    return JobAccepted(job_id=job_request.job_id)
```
