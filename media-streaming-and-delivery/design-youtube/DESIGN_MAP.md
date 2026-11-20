# Design YouTube: prototype design map

## Source and archetypes

Source: [Design YouTube](design-youtube.pdf), all 12 PDF pages, including deep dives
6.1-6.3 and follow-ups 7.1-7.3. Page 12 contains only the website comment UI.

**Media streaming and delivery + asynchronous processing + search and ranking:**
make direct multipart upload, queue-decoupled processing, adaptive segment fetching
through independent CDN caches, and eventual search-index visibility observable.

Work stays on `sd/design-tinder`, explicitly requested by the user. Stage and commit
only `design-youtube/`; preserve unrelated changes. This overrides the skill's
usual `sd/design-youtube` branch and merge workflow. The user authorized completing
all phases in one turn; verification, cold reads, and commits still happen per flow.

## Component table

| Component | Chapter section | Fidelity | Implementation | Port(s) |
| --- | --- | --- | --- | --- |
| Creator / video player | 3.1, 3.2, 6.2 | real | Python HTTP clients; modeled bandwidth and player buffer | outbound |
| API Gateway | 3.1, 3.2 | real | One forwarding process for upload, metadata, and search control calls | 8000 |
| Video Upload Service | 3.2, 5.1 | real | Allocate direct upload URL, record processing metadata, dispatch job | 8100 |
| Video Metadata Service | 3.1, 3.2, 5.2 | real | Metadata owner; publishes live updates for indexing | 8200 |
| Metadata DB | 4.1 | substitute | SQLite keyed by video_id, metadata serialized as JSON | embedded |
| Raw / Processed Video Storage | 3.2, 6.1 | substitute | Separate HTTP blob process backed by SQLite TEXT for seeded ASCII content | 8300 |
| Message Queue | 3.2, 6.1, 6.3 | real | Dedicated Redis, two FIFO lists, competing processing workers | host 6390; container 6379 |
| Video Transcoding Service x2 | 3.2, 6.1, 7.1 | real | Two OS processes consuming different whole-video jobs | 8400, 8401 |
| Decoding and encoding | 6.1 | simulated | Split seeded payload, create four bitrate-proportional renditions, inject work delay | inside workers |
| CDN edge nodes x2 | 3.1, 6.2 | simulated | Two actual caching proxies, independent in-memory caches, injected transit delays | 8500, 8501 |
| Search / indexing service | 4.2, 5.3, 6.3 | real | One process with async indexing consumer and explicit inverted-index query path | 8600 |
| Elasticsearch | 4.2, 6.3 | substitute | Custom inverted index, expressly permitted by 6.3 | inside search |
| Separate Metadata Cache | 3.1, 7.1 | skipped | Trimmed to meet 600-line budget; CDN retains the cache lesson | none |
| Thumbnail generation | 3.2, 6.1 | skipped | Optional preview does not affect delivery; placeholder step removed for budget | none |
| Users / Channels / Comments / Subscriptions / likes | 1, 4.1, 5.4 | skipped | Fixed creator channel_id; engagement CRUD deferred | none |
| Shard lookup / replicated databases / regions | 7.1, 7.2 | skipped | Follow-up extensions, no local durability or failover claim | none |
| Deduplication / tiered storage | 7.3 | skipped | Follow-up extensions | none |

Each service is its own OS process and exposes GET /health. Workers and edges have
separate Procfile entries and INSTANCE_ID values. Redis has a native health check.
Run one prototype on the 8000-8600 ports at a time; Redis is dedicated to this folder.

## Vocabulary

Python service paths are under `src/design_youtube/`.

| Chapter term | Code name |
| --- | --- |
| API Gateway / Load Balancer | api_gateway/app.py; forward_control_request implements forwarding only |
| Video Upload Service | video_upload_service/app.py |
| Video Metadata Service / Videos table | video_metadata_service/app.py; store.py; videos |
| Raw / Processed Video Storage | object_storage/app.py; store.py; parts and objects |
| Message Queue / transcoding job | message_queue.py; youtube:transcoding; TranscodingJob |
| Video Transcoding Service | video_transcoding_service/app.py |
| CDN edge node / cached object | cdn_edge/app.py; cached_objects; ContentObject |
| Search Engine / indexing service | search_service/app.py; documents and postings |
| Video metadata / live indexing update | VideoMetadata; youtube:video_updates |
| Upload metadata / initiation response | UploadRequest; UploadStarted |
| Upload part / assembled raw video / processed object | ContentObject; ASCII string content represents bytes |
| Master manifest / bitrate variant | StreamingManifest; Rendition |
| Streaming video segment | ContentObject at videos/{video_id}/{resolution}/segment_{number} |
| Adaptive Bitrate Streaming / buffer | clients/player.py; select_bitrate; Playback.buffer_seconds |
| processing / live | VideoStatus.PROCESSING / VideoStatus.LIVE |
| Propagated trace | unchanged tracing.py; TraceContext; TraceEnvelope[TranscodingJob] or TraceEnvelope[VideoMetadata] |

Network payloads are Pydantic models. Lists of VideoMetadata are the search response.
Transport acknowledgments also use ContentObject. HTTP forwarding preserves the
serialized body and trace headers. Pydantic models contain all boundary fields;
no invented upload tokens, pagination cursors, or application auth are added.

## Flows and step map

The chapter presents streaming before upload. Build order is **upload + processing
-> streaming -> search**, since playback needs processing artifacts. Tables retain
chapter-local step numbers. Every named service function is in its app.py; player
and creator functions live under clients/. The gateway reuses its single forwarding
step for each control route. Store/queue plumbing is in thin adapter modules.

### A. Streaming (3.1 steps 1-7; 6.2 steps 1-6)

| Step | Chapter step / hop | Function |
| --- | --- | --- |
| A1 | 3.1.1 / 6.2.1: viewer initiates playback | clients/demo_streaming.py: start_playback |
| A2 | 3.1.2 / 6.2.2: client -> gateway -> metadata | clients/upload.py: read_video; gateway: forward_control_request |
| A2a | Metadata -> Videos table by video_id | metadata: read_video_metadata |
| A3 | 3.1.3 / 6.2.3: client -> edge, download master manifest | clients/player.py: download_manifest |
| A4 | 3.1.4 / 6.2.4: client chooses initial/subsequent bitrate | clients/player.py: select_bitrate |
| A5 | 3.1.5: selected edge receives object request | edge: receive_content_request |
| A5a | Edge -> its independent cache | edge: read_cached_object |
| A6 | 3.1.6 / 6.2.5: client sequentially downloads segments | clients/player.py: play_video; download_video_segment |
| A7a | 3.1.7a: edge -> origin on miss | edge: fetch_origin_object; origin: read_storage_object |
| A7b | 3.1.7b: edge stores fetched object | edge: cache_content_object |
| A7c | 3.1.7c: edge -> client | edge: deliver_content_object |
| A8 | 6.2.6: seek to a later segment boundary | clients/player.py: seek_video_segment |

A5-A7 serve manifests as well as segments. CDN selection is configured by the client,
without DNS geolocation. Media flows directly between client, CDN, and origin. The
demo asserts MISS/HIT/MISS across two independent edges, rising/falling bitrate,
and seek(12 seconds) -> segment 6. No actual frames are rendered.

### B. Upload (3.2 upload steps 1-4; 5.1; 6.1 steps 1-2)

| Step | Chapter step / hop | Function |
| --- | --- | --- |
| B1 | Initiate: client -> gateway -> upload, allocate direct URL | gateway: forward_control_request; upload: initiate_video_upload |
| B2 | Client -> object storage, persist numbered parts | clients/upload.py: upload_video_parts; origin: store_upload_part |
| B2a | Complete upload, assemble parts in numeric order | origin: complete_multipart_upload |
| B3 | Upload -> metadata -> Videos table, status processing | upload: create_processing_video; metadata: record_video_metadata |
| B4 | Client -> gateway -> upload -> queue | gateway: forward_control_request; upload: enqueue_transcoding_job |

The chapter numbers metadata creation after upload but explicitly says to create
it at initiation. Accordingly B3 runs during B1, before returning UploadStarted;
B2/B2a follow, then explicit POST /videos/{video_id}/process dispatches the job.
Upload chunks and playback segments are different boundaries. Direct local URLs
substitute for pre-signed S3 URLs; they are not signed or expiring capabilities.

### C. Processing (3.2 transcoding steps 1-3; 6.1 steps 3-8)

| Step | Chapter step / hop | Function |
| --- | --- | --- |
| C1 | Queue -> one of two workers | dequeue_transcoding_job |
| C1a | Worker -> raw object storage | download_raw_video; origin: read_storage_object |
| C2 | 6.1.3: simulate decoding into eight source segments | decode_raw_video |
| C3 | 6.1.4: simulate four bitrate variants | encode_video_resolutions |
| C4 | 6.1.5: create segment objects and master manifest | generate_streaming_segments |
| C5 | 6.1.6: thumbnails | skipped for scope |
| C6 | 6.1.7: worker -> processed object storage | store_transcoded_files; origin: write_processed_object |
| C7 | 6.1.8: worker -> metadata, processing becomes live | update_video_status; metadata: record_video_metadata |

Worker functions live in video_transcoding_service/app.py. Source segments are
independent units inside one worker; 7.1's segment distribution/merge across workers
is deferred. Two workers process two whole videos concurrently. All processed
objects are stored before live publication. CDN caches populate lazily on playback.

### D. Search (4.2, 5.3, 6.3: indexing -> parsing -> ranking)

| Step | Chapter step / hop | Function |
| --- | --- | --- |
| D1 | Metadata owner -> indexing queue after a live write | metadata: publish_video_update |
| D2 | Queue -> async indexing consumer | search: consume_video_update |
| D3 | Metadata snapshot -> document and term postings | search: index_video_metadata |
| D4 | Client -> gateway -> search, normalize query | gateway: forward_control_request; search: parse_search_query |
| D5 | Search -> inverted-index postings, match all terms | search: find_matching_videos |
| D6 | Rank matching documents by popularity | search: rank_video_results |

search_videos orchestrates D4-D6. Index updates first discard the video's old ID
from postings, then add its current terms. This tiny demo scans existing term sets
on update; it does not claim production index-update throughput. Ranking uses
view_count descending, then video_id descending as a deterministic tie-breaker.
No NLP, watch-time personalization, or relevance weight tuning is implied.

## Data model and access semantics

| Store | Keys, payloads, ordering, and access pattern |
| --- | --- |
| metadata.db: videos | video_id INTEGER PRIMARY KEY; metadata JSON TEXT serializes VideoMetadata: channel_id, title, description, tags, status, raw_file_url, manifest_url, trace_id, view_count. Fetch/update by ID. No video bytes in metadata. |
| storage.db: parts | Composite PRIMARY KEY(video_id, part_number), content TEXT. A resent numbered part overwrites only itself; completion uses ORDER BY part_number. |
| storage.db: objects | object_key TEXT PRIMARY KEY, content TEXT. Keys raw/{video_id}, videos/{video_id}/manifest, and videos/{video_id}/{resolution}/segment_{number}. Raw and processed namespaces are separate. |
| Redis youtube:transcoding | RPUSH + competing BLPOP consumers, typed trace envelope containing video_id, raw_file_url, target_resolutions, target_formats. FIFO claim order, concurrent completion order. |
| Redis youtube:video_updates | RPUSH + single BLPOP consumer; typed envelope containing a live VideoMetadata snapshot; sequential indexing updates. |
| Search index | documents[video_id] -> VideoMetadata; postings[lowercase_alphanumeric_term] -> set[video_id]. Query intersects term postings. In memory, empty after restart; no historical rebuild is implemented. |
| Each edge cache | Independent dictionary keyed by immutable processed object path; query cache=false bypasses lookup and fill. |

Both SQLite files initialize the same small schema but only the owning service
uses its relevant tables. Identical primary/composite keys preserve the relevant
lookup, uniqueness, and part-order semantics of the source design.

Redis lists replace the initial Streams proposal: the chapter needs decoupling and
competing workers, without replay or acknowledgment semantics. A popped job can be
lost if its worker dies. No retry, reclaim, or duplicate-execution claim is made.
Redis socket_timeout=None keeps idle blocking consumers alive with redis-py 8.1.

## Scale-down mapping

| Chapter quantity | Demo quantity | Relationship preserved |
| --- | --- | --- |
| 100k uploads/day, 50 million views/day | edge experiment: one upload and 500 segment-view requests per arm | 500:1 read/upload workload skew; no production throughput claim |
| 500 MB raw video | 256 KiB ASCII payload, four 64 KiB upload parts | Interrupted upload can retain completed parts |
| 240p / 480p / 720p / 1080p | Same labels, synthetic 64 / 128 / 256 / 512 Kibit/s | 1:2:4:8 rendition byte sizes |
| 2-10-second streaming segments | Eight 2-second segments | Quality changes and seeking at segment boundaries |
| Many workers and CDN locations | Two whole-video workers, two independent edges | Competing consumers and independent cache warmth |
| Edge avoids distant origin | 80 ms injected origin transit; 5 ms edge delivery | Hit bypasses origin HTTP and injected transit |
| Changing network speed | Fixed low -> high -> low schedule | Identical bandwidth schedule for fixed vs adaptive playback |
| Async search indexing | INDEX_DELAY default 0.5 seconds | Live metadata can precede searchable content |

Encoding, bandwidth, and delays are teaching constants, not YouTube measurements.
The player adds observed HTTP duration to modeled media_bits / bandwidth, then
updates buffer and effective throughput. It does not sleep through virtual playback
or decode media. Stall and playback metrics are modeled; hop latency and CDN
experiment response times are actual elapsed time. Startup buffering is included
in the stall metric; playback completion includes draining the remaining buffer.

## Experiments

Each script prints one comparison table and accepts CLI configuration. Both arms
use identical seeded media and load. Fresh video IDs give disjoint, cold cache keys;
index-freshness arms restart the dedicated stack to clear queues/index state.

1. upload_resume (3.2): interrupt after two parts; whole-file restart vs remaining
   parts only. Compare total upload bytes and part PUT requests, including attempts
   before interruption. Verify assembled bytes for both arms.
2. edge_caching (3.1, 6.2): cache=false vs cache=true over the same seeded popularity
   distribution, default 500 segment-view requests per upload. Compare actual
   origin reads/bytes, hit ratio, and median/p95 response latency.
3. adaptive_bitrate (6.1, 6.2): fixed 1080p vs adaptive selection over identical
   payloads and bandwidth schedule. Use equivalent cold-edge conditions; compare
   modeled stalls/completion time and mean selected bitrate.
4. index_freshness (6.3): short vs long INDEX_DELAY over identical sequential upload
   and search polls; compare live-to-searchable lag and temporary misses. The script
   manages make down/up-bg between arms and leaves the final arm's services running.

## Assumptions and out of scope

The chapter lists no explicit exclusions; these are prototype scope decisions.

- Normalize Live/live to live; keep the chapter's initial processing state.
- The typed JSON master manifest replaces HLS/DASH syntax. Its Rendition entries
  carry every variant's bitrate and segment paths; no redundant resolution_urls
  map or convenience /stream redirect is implemented. target_formats=[demo]
  avoids claiming real codec transcoding. Payloads are not browser-playable media.
- Thumbnail generation and the separate metadata cache were trimmed at the search
  gate to meet the unchanged 600-line package budget. CDN caching remains visible.
- Metadata schema names and counters vary in source examples; use view_count and
  omit unused upload_date/duration fields. Seeded media has fixed demo duration.
- Fixed demo channel_id replaces account/channel tables. Likes, comments,
  subscriptions, watch history, captions, and personalized recommendations add
  CRUD or modeling without changing the selected execution mechanisms.
- Reviewed 7.1-7.3 follow-ups are deferred beyond process replicas and edge caching:
  metadata shards, per-video segment fanout/merge, multi-region deployment,
  replicated DB failover, content deduplication, and hot/warm/cold tier scheduling.
- Transcoding-failure state is described in 3.2, but this happy-path prototype has
  no failure/recovery experiment. Unexpected failures raise and stop the consumer;
  its health check then fails. Data persistence does not imply cloud durability.

## Left out on purpose

No cache eviction policy or memory bound (the chapter does not teach one), account
security, TLS, rate limiting, moderation/copyright enforcement, DRM,
ads, live broadcast ingest, real codec tooling, thumbnail editing, orchestration,
stats endpoints, generic retry policies, dead letters, queue recovery, transactional
outbox, distributed locks, idempotency framework, pagination tokens, cache-coherence
protocols, index rebuild service, or automatic cleanup scheduler.

## Tracing and verification

The tracing template stays unchanged. HTTP carries trace headers; queue envelopes
preserve IDs and timestamps. Upload, worker, storage, metadata, and indexing hops
share an upload trace. Playback and query actions get their own forced-sampled
traces. Each demo finishes with print_trace. Every gate runs the current demos,
make down, make check, a cold read, and a local commit. Checker limits stay intact.
The Makefile points at the existing .agents checker, correcting the template's
absent .claude path. clients/processes.py starts Honcho in a detached session so
trace pipes stay live across shell invocations; shutdown waits before Redis stops.
