# Run the YouTube design

This prototype makes three paths visible: upload and asynchronous processing,
adaptive playback through two CDN edges, and asynchronous search indexing. HTTP,
Redis, storage, worker processes, and cache hits are real. Encoding and network
bandwidth are simulations. The manifest is typed JSON and the segments are seeded
ASCII content, so this is a CLI learning tool rather than playable video.

The [design map](DESIGN_MAP.md) connects every step to the supplied
[chapter](design-youtube.pdf), including the scope cuts and follow-up topics.

## Start here

You need `uv`, Docker with Compose, and the service ports in the design map free.
`uv` installs Python 3.13 and the locked dependencies when needed.

From the repository root:

```sh
cd design-youtube
make up-bg
make demo
make check
make down
```

Watch for `All services healthy`, three successful demo summaries, and the merged
trace after each demo. `make check` runs Ruff, strict Pyright, and the unchanged
readability checker. The package uses 597 of the allowed 600 lines, excluding the
unchanged tracing template. Limits also apply to individual files and functions.

`make down` stops the problem's services and dedicated Redis container. SQLite
files and logs remain for inspection. The next startup clears JSON trace files;
the search index and Redis queues are ephemeral. Demos create fresh fixtures and
do not depend on a previous run's video IDs.

## 1. Follow an upload into the worker pool

```sh
make up-bg
make demo-upload
```

Watch for numbered part writes at `storage`, followed by `ENQUEUE` at `upload`,
`DEQUEUE` at one `transcoder` process, processed object writes, and a metadata
transition from `processing` to `live`. Parts go straight from the creator to
object storage; the gateway carries control requests. The creator verifies that
assembling parts in numeric order reproduces the original payload exactly.

The demo uploads two videos concurrently. To see that different workers claim
their jobs, inspect both worker logs:

```sh
rg '"event":"DEQUEUE"' logs/transcoder_*.jsonl
```

One worker processes an entire video; this does not demonstrate distributing a
single video's segments across several workers. That follow-up is deferred.

Chapter: **3.2 Video Upload & Processing Architecture**, **5.1**, and **6.1**.

Read [the upload service](src/design_youtube/video_upload_service/app.py) from
`initiate_video_upload`, then [the worker](src/design_youtube/video_transcoding_service/app.py)
from `dequeue_transcoding_job`. Its consumer loop calls the numbered processing
steps in order. Store and queue operations are in thin adapters, and resource
creation/shutdown is in `wiring.py`.

## 2. Fetch segments through independent edges

```sh
make demo-streaming
```

Watch the player fetch metadata through the gateway, then download its manifest
and segments directly from an edge. A miss causes a real HTTP call to origin and
a cache fill. A repeat at the same edge is a hit. The other edge still misses.
The demo asserts `MISS/HIT/MISS`, then raises and lowers quality as bandwidth
changes, and seeks to segment 6 for playback time 12 seconds.

This excerpt came from a verified run; your IDs and times will differ:

```text
17:51:11.895  edge#edge_1       CACHE_MISS 8febf7a5  videos/1795090870991972000/240p/segment_0 +108.0ms
17:51:11.985  edge#edge_1       DELIVER    8febf7a5  bytes=16384                          +197.6ms
17:51:11.987  edge#edge_1       CACHE_HIT  8febf7a5  videos/1795090870991972000/240p/segment_0 +199.6ms
17:51:11.992  edge#edge_1       DELIVER    8febf7a5  bytes=16384                          +205.3ms
17:51:11.996  edge#edge_2       CACHE_MISS 8febf7a5  videos/1795090870991972000/240p/segment_0 +209.1ms
```

The player computes effective download duration as actual HTTP time plus modeled
`media_bits / bandwidth`, then updates throughput and buffer state. It does not
wait through virtual playback or render frames. Hop times in the trace are actual
elapsed times; player stalls and completion time are explicitly modeled.

Chapter: **3.1 Video Streaming Architecture** and **6.2 Video Streaming**.

Read [the CDN flow](src/design_youtube/cdn_edge/app.py) from
`receive_content_request`, then [the player](clients/player.py) from `play_video`.
Each edge owns a simple dictionary of immutable objects. Cache eviction and a
separate metadata cache are outside this prototype's scope.

## 3. Watch indexing lag and stale postings disappear

```sh
make demo-search
```

Watch a video become live before the delayed indexing consumer writes its term
postings. The first search can miss while the metadata API already returns live.
The demo then verifies popularity ranking, changes a title, waits for indexing,
and verifies that the video's old term postings no longer match.

The index contains lowercase alphanumeric terms from title, description, and tags.
Queries intersect postings for every term, then sort matches by view count and
video ID. A fixed demo channel ID replaces account/channel management.

Chapter: **4.2 Search Indexes**, **5.3**, and **6.3 Video Search**.

Read [the metadata publisher](src/design_youtube/video_metadata_service/app.py)
from `publish_video_update`, then [the search service](src/design_youtube/search_service/app.py)
from `consume_video_update`. Compare this write path with `search_videos`.
The in-memory index starts empty after a restart; historical rebuilding is omitted.

## 4. Compare the chapter's tradeoffs

Keep services running for the first three commands:

```sh
make exp-upload_resume
make exp-edge_caching
make exp-adaptive_bitrate
make exp-index_freshness
```

Each command prints one table. Both sides use identical seeded media and load.
The cache experiment uses 500 segment requests per arm and takes about a minute.
Origin counters cover those segment requests, excluding fixture/manifest setup.
Fresh video IDs keep both arms' segment keys cold without clearing another arm's
cache. Both playback arms start cold as well.

The indexing experiment manages `make down` / `make up-bg` between its two arms,
clearing problem-owned Redis and in-memory index state. It sends exactly 60 search
polls per arm at the same interval and measures from the live-write trace timestamp
to the first observed matching result. It leaves the final arm's stack running;
its lifecycle output is in `logs/indexing-lifecycle.txt`.

Observed verification results, with machine-dependent timings:

| Comparison | Before | After |
| --- | --- | --- |
| Full restart vs remaining upload parts | 6 PUTs; 393,216 bytes | 4 PUTs; 262,144 bytes; exact assembled content |
| Cache disabled vs enabled, 500 segment requests | 500 origin GETs; 0% hits | 8 origin GETs; 98.4% hits |
| Edge response median / p95 | 97.75 / 103.24 ms | 8.99 / 15.30 ms |
| Fixed 1080p vs adaptive, modeled stalls | 35.99 seconds | 5.10 seconds |
| Fixed vs adaptive, modeled completion | 51.99 seconds | 21.10 seconds |
| Index delay 50 ms vs 500 ms | 105.86 ms observed visibility lag; 0 misses | 524.05 ms lag; 19 misses |

Playback stall time includes startup buffering. Completion includes draining the
remaining buffer after the final download. These modeled times do not describe
real codec performance.

Chapter: **3.2** resumable uploads, **3.1/6.2** edge caching, **6.1/6.2** adaptive
streaming, and **6.3** index freshness. Experiment code lives in `experiments/`.

CLI options are passed through `ARGS`, for example:

```sh
make exp-edge_caching ARGS="--requests 100 --seed 7"
make exp-upload_resume ARGS="--mode resume --seed 7"
make exp-index_freshness ARGS="--delays 0.05 1.0 --polls 100"
```

## 5. Inspect one request and shut down

Copy an eight-character trace ID from a demo's output:

```sh
make trace TRACE=your_trace_id
make check
make down
```

Watch the same ID cross HTTP, queues, the worker, and storage. All processes write
JSON lines even when console sampling is disabled. For live service output, use
`make up` in one terminal and run demos in another, or inspect `logs/honcho.out`
after `make up-bg`. The launcher uses a detached Honcho session so logging keeps
working across terminal invocations. For foreground `make up`, press Ctrl+C in its
terminal before `make down`. Each service's `/health` is excluded from
request traces; worker/search health fails if its background consumer has stopped.

The full schema and preserved ordering/uniqueness semantics are in the design map.
No authentication, TLS, retries, job recovery, multi-region replication, thumbnail
generation, or engagement CRUD is implemented. A popped Redis-list job is lost if
its worker dies; the demo makes no failover or production-durability claim.

## Things to try

- Remove the `ORDER BY part_number` guarantee in `store.py` and reverse the creator's
  part-send order. The exact-content assertion reveals why assembly order matters.
- Change the safety margin in `select_bitrate`, or pass eight different bandwidth
  values with `make exp-adaptive_bitrate ARGS="--bandwidths 90000 90000 90000 90000 90000 90000 90000 90000"`.
  Watch selected quality and modeled buffer underflow change.
- Run `make down`, then `ORIGIN_DELAY=0 make up-bg` and the cache experiment.
  Watch the latency gap narrow while the origin-read savings remain visible.
- Run `make exp-index_freshness ARGS="--delays 0.05 1.0 --polls 100"` and compare
  temporary misses. Extend the polling window when increasing the delay further.
- In `index_video_metadata`, omit discarding old postings before adding new ones.
  `make demo-search` then fails its assertion about the renamed video's old terms.
