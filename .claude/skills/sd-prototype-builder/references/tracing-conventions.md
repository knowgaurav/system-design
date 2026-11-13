# Tracing Conventions

Tracing is what turns a prototype into a learning tool. The user should be able to pick any one request, follow it across every process it touches, and see how long each hop took. Every prototype uses the same format, so traces from different problems look alike and can be compared.

## Trace identity

- **`trace_id`**: 8 lowercase hex characters (`uuid4().hex[:8]`), created by whoever starts the flow (a client, a scheduler tick, a producer). If a request arrives at an entry service without one, that service creates it.
- **`origin_ts_ns`**: `time.time_ns()` taken when the trace is created. Every later hop computes its elapsed time as `now - origin_ts_ns`. All processes run on one machine and share a clock, so this end-to-end latency is accurate.
- One user action = one trace. If one action legitimately causes many independent units of work (e.g., a crawler seed producing many page fetches), each child gets its own `trace_id` (`new_trace(parent=...)`), and every event it logs records `parent=<parent_trace_id>` in its attributes.

## Propagation

Every boundary carries both fields. Nothing is lost between processes.

| Boundary | How |
|---|---|
| HTTP request | headers `x-trace-id` and `x-origin-ts-ns` |
| Broker message, queue job, stream entry | wrapped in a parametrized `TraceEnvelope[PayloadModel]`: `{trace_id, origin_ts_ns, sampled, payload}` |
| SSE / WebSocket event to a client | `trace_id` and `origin_ts_ns` fields included in the event data |
| Database row written by a traced flow | a `trace_id` column, when it helps explain a later read (e.g., playback, a retried job) |

## Event vocabulary

Use only these events, `TraceEvent(StrEnum)`, so traces read the same everywhere:

| Event | Meaning |
|---|---|
| `RECV` / `SEND` | an HTTP request received / response sent (logged by the middleware) |
| `CALL` | an outbound HTTP call to another service |
| `PUBLISH` / `CONSUME` | a pub/sub or stream message out / in |
| `ENQUEUE` / `DEQUEUE` | a queue job in / out |
| `READ` / `WRITE` | a datastore read / write |
| `CACHE_HIT` / `CACHE_MISS` | a cache lookup result |
| `DELIVER` | a push to end clients (SSE, WebSocket, notification) |
| `LOCK` / `UNLOCK` | a lock, lease, or reservation taken / released |
| `RETRY` / `DROP` / `REJECT` | retried, intentionally discarded, or refused (rate limit, conflict, validation) |
| `STATE` | a component's state changed (subscribed, rebalanced, leader elected, node joined) |
| `ERROR` | an unexpected failure |

If a mechanism truly fits none of these, add one event, name it in `DESIGN_MAP.md`, and keep it in `UPPER_SNAKE_CASE`.

## Output format

Each process writes two outputs.

**Console line** (stdout, shown through honcho):

```
HH:MM:SS.mmm  service#instance  EVENT      trace_id  detail                         +elapsed
```

```
14:52:01.204  api#1             RECV       a3f9c21e  POST /v1/orders                  +0.0ms
14:52:01.206  api#1             WRITE      a3f9c21e  orders (order_id=o42)            +1.9ms
14:52:01.207  api#1             PUBLISH    a3f9c21e  orders.created                   +2.6ms
14:52:01.211  worker#2          CONSUME    a3f9c21e  orders.created                   +6.8ms
14:52:01.230  worker#2          LOCK       a3f9c21e  inventory:sku-9                  +25.4ms
```

Columns are fixed-width so the eye can scan them. `detail` is short and concrete: a route, topic, key, or count.

**JSON lines** (`logs/<service>_<instance>.jsonl`, one file per process so writes never interleave):

```json
{"ts_ns": 1763045521204000000, "service": "api", "instance": "1", "event": "RECV", "trace_id": "a3f9c21e", "detail": "POST /v1/orders", "elapsed_ms": 0.0, "attributes": {}}
```

The JSON files feed `make trace` and the experiments' metrics. Clear `logs/` on `make up`.

## Volume control

Load generators can send thousands of requests. Tracing must keep the story readable:

- **Sampling**: `TRACE_SAMPLE_RATE` (default `0.01`) decides whether a new trace is logged to the console. The header `x-trace-sampled: 1` forces sampling, and every `make demo-*` sets it. JSON lines are always written, so metrics stay complete.
- **Aggregation for fanout**: when one hop affects many recipients, log one line per hop with a count (`DELIVER  a3f9c21e  → 167 clients`), not one line per recipient. Log individual recipients only when there are 5 or fewer.

## The `tracing.py` contract

The template's `tracing.py` implements everything above. Services use it and nothing else for output. Its public API:

| Name | Use |
|---|---|
| `configure_tracing(service_name, instance_id)` | call once at process start, before anything is traced |
| `new_trace(sampled=False, parent=None)` | start a trace (clients, producers, schedulers) |
| `trace_event(event, trace_context, detail, **attributes)` | log one hop |
| `TraceMiddleware` | add to every FastAPI app; logs `RECV` / `SEND`, skips `/health` |
| `get_trace_context` | FastAPI dependency returning the current request's `TraceContext` |
| `TraceEnvelope[PayloadModel].wrap(payload, trace_context)` | wrap a broker or queue message; consumers parse with `TraceEnvelope[PayloadModel].model_validate_json(raw)` and call `.trace_context()` |
| `trace_headers(trace_context)` | headers for any outbound HTTP call |
| `traced_request(http_client, method, url, trace_context, ...)` | outbound HTTP call that adds headers and logs `CALL` |
| `print_trace(trace_id)` | print one trace and its children, merged across processes |

Always parametrize `TraceEnvelope`. An unparametrized envelope serializes its payload as `{}`.

## Make targets

- `make trace TRACE=<trace_id>`: merges every `logs/*.jsonl`, keeps lines for that trace (and its children), sorts by `ts_ns`, and prints them in the console format.
- `make demo-<flow>`: runs `clients/demo_<flow>.py`, which starts a forced-sampled trace and ends with `print_trace`, so every demo finishes with the full hop-by-hop story.
