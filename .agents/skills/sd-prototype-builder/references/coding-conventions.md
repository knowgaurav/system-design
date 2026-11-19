# Coding Conventions

These apply to every file in every prototype. The user reads this code to learn how the chapter's design becomes real calls, so readability comes first: code that works but can't be followed is a failed prototype. `make check` enforces most of this; run it and fix everything before each STOP.

## The code reads like the chapter

- **One step, one function.** Every numbered step of a flow in `DESIGN_MAP.md` is one function in the service's `app.py`. The endpoint or consumer loop calls the step functions in order and does nothing else, so reading it top to bottom reads the flow.
- **Chapter vocabulary.** Components, messages, and steps keep the chapter's words. If the chapter says "Regional Aggregator", the package is `regional_aggregator`, never `relay`.
- **Verb plus object.** Step functions are named for what the step does to what: `subscribe_gateway_to_topic`, `push_comment_to_viewers`. Never one-word names such as `attach`, `frame`, `batch`, `consume`, or `history`.
- **Happy path only.** Write the mechanism the chapter teaches. Leave out cursor encoding, pagination tokens, de-duplication, locks, stats endpoints, retries, recovery, and validation beyond Pydantic field types, unless the chapter teaches that mechanism. A failure case appears only as an experiment.

## File layout

Each file has one job, so the reader knows where to look:

| File | Holds | Reading order |
|---|---|---|
| `<service_name>/app.py` | the flow: endpoints, consumer loops, and their step functions | first |
| `models.py` | every payload that crosses a network boundary | second |
| `<store>.py`, `broker.py`, `queue.py` | thin adapters over infrastructure, with methods named for the access pattern (`insert_comment`, `read_comments_in_window`) | when a step calls them |
| `wiring.py` | plumbing: `lifespan`, client creation, FastAPI dependencies and their `Annotated` aliases | last, if at all |
| `settings.py` | env config | last, if at all |
| `tracing.py` | the template, unchanged | never |

Nothing but flow goes in `app.py`. Typing workarounds for untyped libraries (`cast`, narrowing helpers) live in the adapters, never in `app.py`.

## Budgets

`make check` fails when any of these is exceeded:

| Budget | Limit |
|---|---|
| Function body | 25 lines |
| File | 150 lines |
| Control-flow nesting (`if`, `for`, `while`, `try`, `match`) | 2 levels |
| Whole package, excluding `tracing.py` | `LINE_BUDGET` in the Makefile (600) |

When a budget is exceeded, split by chapter step or cut what the chapter doesn't teach. Never squeeze code to fit by shortening names, joining statements, or packing logic into one expression.

## Naming

- `snake_case` for functions, variables, modules, and packages. `PascalCase` for classes. `UPPER_SNAKE_CASE` for module-level constants.
- No short or vague names: never `x`, `i`, `temp`, `data`, `res`, `msg`, `obj`, `val`. Loop variables name the thing (`for comment in comments`). The only allowed short name is `_` for a discarded value.
- A name says what the value is in the design: `viewer_queue`, not `queue`; `resume_position`, not `cursor`; `http_client`, not `http`.
- A flag is a `bool` and a reason is a `str`; never one field doing both.

## Docstrings and comments

- Each `app.py` opens with a module docstring that names the service and chapter section, then lists the flow's steps with their function names. It is the file's table of contents.
- Every function in `app.py` has a one-line docstring naming its flow and step: `"""Read flow, step 4: push the comment to every viewer of this stream."""`.
- Other functions may have a one-line docstring when the name alone doesn't say why the function exists. Docstrings are always one line.
- No comments inside function bodies. If a line needs explaining, it becomes a named step.
- A comment directly above a function is allowed only to flag something important the code can't express, e.g. `# Pub/Sub does not buffer for disconnected subscribers; missed comments are read back from the store.`

## Plain Python

One idea per line. Prefer the longer, obvious form.

| Write | Never |
|---|---|
| `if` / `else` statements | a conditional expression inside another conditional expression |
| one assignment per line | `self.settings, self.broker = settings, broker` |
| a `for` loop with a named step inside | a comprehension with two `for` clauses, or one that filters and transforms across many lines |
| a small named function | a `lambda` holding logic |
| an early `return` or `continue` | another level of nesting |

```python
# Hard to follow
resume_position = (
    decode(latest) if last_event_id is None else (START if last_event_id == "0" else decode(last_event_id))
)

# Clear
if last_event_id is None:
    resume_position = latest_position
else:
    resume_position = parse_position(last_event_id)
```

## Types

- Type hints on every parameter and return value, including `-> None`.
- Modern syntax only: `list[str]`, `dict[str, int]`, `X | None`, PEP 695 `type` aliases, `typing.Self`. Never `List`, `Dict`, `Optional`, `Union`, or `TypeAlias`.
- Every payload that crosses a network boundary (HTTP body, broker message, queue job, SSE/WebSocket event) is a Pydantic v2 model. In-process value objects use `@dataclass(slots=True, frozen=True)`.
- Use `enum.StrEnum` for fixed vocabularies.
- Use `Annotated[..., Depends(...)]` for FastAPI dependencies, defined once as aliases in `wiring.py`.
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

## Async, errors, and output

- All I/O is async. No blocking calls (`time.sleep`, sync DB or HTTP clients) inside async code.
- Shared resources (store clients, broker connections, HTTP clients) are created and closed in `lifespan`, in `wiring.py`.
- Let unexpected errors raise. No bare `except` or `except Exception`. Catch a specific exception only where the chapter's design depends on it (e.g., rejecting a duplicate booking), and log that path through tracing.
- Services never `print`; all service output goes through `tracing.py`. Clients and experiments may print final summary tables.

## Tooling

- `uv` for dependencies and running. Python 3.13.
- `make check` runs `ruff check`, `ruff format --check`, `pyright`, and the readability budgets. It must pass before every STOP.

## Style reference

This shows style only; it is not tied to any particular problem.

```python
"""Job API: submit flow (chapter section 3.1).

Submit flow:
1. submit_job             accept the request and run the steps below
2. record_job_as_pending  store the job so a crash cannot lose it
3. enqueue_job            put the job on the queue for its priority
"""

from fastapi import APIRouter, status

from job_scheduler.job_queue import JobQueue
from job_scheduler.job_store import JobStore
from job_scheduler.models import JobAccepted, JobRequest
from job_scheduler.tracing import TraceContext, TraceEnvelope, TraceEvent, trace_event
from job_scheduler.wiring import JobQueueDependency, JobStoreDependency, TraceDependency

router = APIRouter()


@router.post("/v1/jobs", status_code=status.HTTP_202_ACCEPTED)
async def submit_job(
    job_request: JobRequest,
    job_store: JobStoreDependency,
    job_queue: JobQueueDependency,
    trace_context: TraceDependency,
) -> JobAccepted:
    """Submit flow, step 1: accept a job and hand it to the queue."""
    await record_job_as_pending(job_request, job_store, trace_context)
    await enqueue_job(job_request, job_queue, trace_context)
    return JobAccepted(job_id=job_request.job_id)


async def record_job_as_pending(
    job_request: JobRequest, job_store: JobStore, trace_context: TraceContext
) -> None:
    """Submit flow, step 2: store the job so a crash cannot lose it."""
    await job_store.insert_pending_job(job_request)
    trace_event(TraceEvent.WRITE, trace_context, f"jobs (job_id={job_request.job_id})")


async def enqueue_job(
    job_request: JobRequest, job_queue: JobQueue, trace_context: TraceContext
) -> None:
    """Submit flow, step 3: put the job on the queue for its priority."""
    queue_name = f"jobs:{job_request.priority}"
    job_envelope = TraceEnvelope[JobRequest].wrap(job_request, trace_context)
    await job_queue.add_job(queue_name, job_envelope)
    trace_event(TraceEvent.ENQUEUE, trace_context, queue_name)
```
