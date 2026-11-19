# Design YouTube: prototype design map

## Source and scope

Source: [Design YouTube](design-youtube.pdf), all 12 PDF pages, including sections
6.1-6.3 and follow-ups 7.1-7.3. Page 12 contains only the website's comment UI.
This map is the implementation contract. Upload and transcoding are implemented;
streaming is implemented; search and experiments follow in dependency order.

Work stays on the current `sd/design-tinder` branch, as explicitly requested by the
user. Only `design-youtube/` is staged or committed. Existing Tinder work stays
untouched. This overrides the skill's normal `sd/design-youtube` branch workflow.

## Archetypes

**Media streaming and delivery + asynchronous processing + search and ranking:**
make direct multipart upload, queue-decoupled transcoding, adaptive segment
fetching through caching edges, and eventual search-index freshness visible.

## Component table

| Component | Chapter section | Fidelity | Implementation | Port(s) |
| --- | --- | --- | --- | --- |
| Creator and player clients | 3.1, 3.2, 6.2 | real | Python HTTP clients in `clients/`; player tracks throughput and buffer seconds | outbound only |
| API Gateway | 3.1, 3.2 | real | FastAPI forwarding control requests over HTTP | 8000 |
| Video Upload Service | 3.2, 5.1 | real | FastAPI upload initiation and processing dispatch | 8100 |
| Video Metadata Service | 3.1, 3.2, 5.2 | real | FastAPI owns metadata creation, reads, and live-state updates | 8200 |
| Metadata DB | 4.1 | substitute | SQLite through `aiosqlite`, primary-key video lookup; no transaction-contention lesson | embedded in metadata service |
| Metadata Cache | 3.1, 7.1 | real | Redis cache-aside entries, invalidated when the video becomes live | Redis below |
| Raw and Processed Video Storage | 3.2, 6.1 | substitute | One HTTP blob service, separate raw/processed namespaces in SQLite BLOB tables; preserves direct access and object keys without cloud durability | 8300 |
| Message Queue | 3.2, 6.1 | real | Redis lists with FIFO append/pop and competing workers, separate transcoding and indexing queues | host 6390, container 6379 |
| Video Transcoding Service workers | 3.2, 6.1, 7.1 | real | Separate processes consume whole-video jobs; `INSTANCE_ID=worker_1` and `worker_2`; each exposes health | 8400, 8401 |
| Codec processing and thumbnail generation | 6.1 | simulated | Seeded bytes, rendition sizes proportional to bitrate, simulated encoding delay, placeholder thumbnail bytes | inside workers |
| CDN edge nodes | 3.1, 6.2 | simulated | Two independent HTTP caching proxies, bounded in-memory LRU, injected origin and delivery latency; real HTTP misses and hits | 8500, 8501 |
| Search Service / indexing service | 4.2, 5.3, 6.3 | real | One process: async indexing consumer and HTTP queries over an explicit in-memory inverted index | 8600 |
| Elasticsearch | 4.2, 6.3 | substitute | Custom inverted index, expressly permitted by 6.3; makes postings and scoring readable | inside search service |
| Users, Channels, Comments, Subscriptions, likes | 1, 4.1, 5.4 | skipped | Fixed channel identity in demo input; account and engagement CRUD deferred | none |
| Metadata shard lookup, replicated DBs and regions | 7.1, 7.2 | skipped | Follow-up extensions; this prototype makes no failover or durability claims | none |
| Deduplication and tiered storage | 7.3 | skipped | Follow-up extensions; no content hashes, perceptual models, or storage tier scheduler | none |

Every service is a separate OS process. Replicas have separate Procfile entries.
Redis is dedicated to this problem; teardown must not stop another prototype's
Redis. Run only one prototype using the 8000-8600 service ports at a time.
Each service has `GET /health`; Redis uses its native health check.

## Vocabulary

All Python paths below are under `src/design_youtube/` unless marked `clients/`.

| Chapter term | Code name |
| --- | --- |
| API Gateway / Load Balancer | `api_gateway/app.py`; only forwarding is implemented |
| Video Upload Service | `video_upload_service/app.py` |
| Video Metadata Service | `video_metadata_service/app.py` |
| Video Transcoding Service | `video_transcoding_service/app.py` |
| Blob / Object Storage | `object_storage/app.py`; `store.py` adapter |
| Raw Video Storage / Processed Video Storage | `raw_parts`, `raw_videos`, `processed_objects` tables |
| Metadata DB / Videos table | `store.py`; `videos` table |
| Metadata Cache | `message_queue.py`; `youtube:metadata:{video_id}` |
| Message Queue | `message_queue.py`; `youtube:transcoding` list |
| Transcoding job | `TranscodingJob`: `video_id`, `raw_file_url`, `target_resolutions`, `target_formats` |
| Search indexing update | `VideoMetadata` update; `youtube:video_updates` list |
| Search Engine / Search Service | `search_service/app.py`; `inverted_index.py` |
| Inverted index | `postings`: normalized term to set of `video_id` values |
| Search document / query / results | `VideoDocument`, `SearchQuery`, `SearchResults` |
| CDN edge node / cached object | `cdn_edge/app.py`; `edge_cache.py`; `ContentObject` |
| Video metadata / upload request | `VideoMetadata`, `UploadRequest` |
| Upload response / chunk / completion | `UploadStarted`, `UploadPart`, `UploadCompleted` |
| Status update / processing response | `VideoStatusUpdate`, `ProcessingStarted` |
| Streaming manifest / rendition / segment | `StreamingManifest`, `Rendition`, `VideoSegment` |
| Thumbnail | `thumbnail_url`; placeholder stored with processed objects |
| Adaptive Bitrate Streaming / player buffer | `clients/player.py`; `select_bitrate`, `buffer_seconds` |
| processing / live | `VideoStatus.PROCESSING`, `VideoStatus.LIVE` |
| Propagated trace / queued envelope | unchanged template's `TraceContext`, `TraceEnvelope[TranscodingJob]`, `TraceEnvelope[VideoMetadata]` |

Network control payloads and queued messages are Pydantic models in `models.py`.
`ContentObject` carries seeded ASCII byte content as a JSON string;
report media byte counts separately from JSON overhead. The manifest is a typed
JSON teaching substitute for HLS/DASH syntax, not a browser-playable media file.
All resolution URLs refer to one master teaching manifest containing every rendition.
The player uses a mutable `Playback` dataclass for its buffer counters.

## Flows and step map

Presentation follows the chapter: streaming, upload, transcoding, then search.
**Build order is upload + transcoding -> streaming -> search**, because each
consumer needs artifacts produced by earlier flows. Implement one flow per gate.
Repeated infrastructure operations use adapters; step functions stay in the
owning service's `app.py`. Client steps stay in `clients/`, where the player runs.

### A. Video streaming (3.1 steps 1-7; 6.2 steps 1-6)

Demo: `clients/demo_streaming.py`, implemented after flow B+C.

| Step | Chapter step | Hop | Function |
| --- | --- | --- | --- |
| A1 | 3.1.1 / 6.2.1: user initiates playback | client | `start_playback` in client |
| A2 | 3.1.2 / 6.2.2: fetch details | client -> gateway -> metadata service | `fetch_video_metadata` in client; `forward_control_request` in gateway |
| A2a | Metadata retrieval through cache and DB | metadata service -> Redis -> SQLite on miss | `read_video_metadata` in metadata service; traces miss/read/fill or hit |
| A3 | 3.1.3 / 6.2.3: download manifest | client -> selected CDN edge | `download_manifest` in client |
| A4 | 3.1.4 / 6.2.4: pick initial bitrate, then adapt | client, from observed throughput and buffer | `select_bitrate` in client |
| A5 | 3.1.5: nearest edge serves content | client -> edge chosen by demo configuration | `receive_content_request` in edge |
| A6 | 3.1.6 / 6.2.5: continuously fetch segments | client -> same edge | `download_video_segment` in client, repeated in segment order |
| A7a | 3.1.7a: fetch absent segment | edge -> origin blob service | `fetch_origin_object` in edge, called only on cache miss |
| A7b | 3.1.7b: cache fetched segment | edge -> its independent LRU | `cache_content_object` in edge |
| A7c | 3.1.7c: deliver content, including cache hits | edge -> client | `deliver_content_object` in edge |
| A8 | 6.2.6: seek or finish | client selects next segment or stops | `seek_video_segment` in client |

A5-A7 are the CDN subflow for manifests as well as segments. `read_cached_object`
is its lookup step before A7a and logs `CACHE_HIT` or `CACHE_MISS`. Blob reads
terminate in `read_storage_object` in `object_storage/app.py`.
The demo requests the same segment twice at one edge and once at the other;
only the repeat at the same edge is a hit. No media request traverses the gateway.
Seeking maps playback seconds to a segment index without downloading earlier ones.

### B. Video upload (3.2 upload steps 1-4; 5.1; 6.1 steps 1-2)

First demo: `clients/demo_upload.py`, covering B+C end to end.

| Step | Chapter step | Hop | Function |
| --- | --- | --- | --- |
| B1 | Initiating the upload | client -> gateway -> upload service | `forward_control_request` in gateway; `initiate_video_upload` endpoint in upload service |
| B1a | Allocate direct object-storage URL | upload service -> client | `initiate_video_upload` in upload service |
| B2 | Upload to Object Storage | client -> blob service, numbered parts | `upload_video_parts` in client; `store_upload_part` in blob service |
| B2a | Finish multipart upload in part order | client -> blob service | `complete_multipart_upload` in blob service |
| B3 | Metadata creation, at initiation as the chapter specifies | upload service -> metadata service -> SQLite | `create_processing_video` in upload service; `record_processing_video` in metadata service |
| B4 | Complete upload and send transcoding job | client -> gateway -> upload service -> Redis | `forward_control_request` in gateway; `enqueue_transcoding_job` in upload service |

Chapter step B3 says the row is created when upload is initiated, despite being
listed after uploading. Therefore B1a and B3 run before returning `UploadStarted`,
then B2/B2a run, then B4. The row starts as `processing`, matching the chapter.
An interrupted-upload experiment resumes by resending the known unfinished part;
no speculative retry loop is added to the happy path.

### C. Video transcoding (3.2 transcoding steps 1-3; 6.1 steps 3-8)

| Step | Chapter step | Hop | Function |
| --- | --- | --- | --- |
| C1 | Processing the job | Redis -> one worker | `dequeue_transcoding_job` in transcoding service |
| C1a | Download raw file | worker -> blob service | `download_raw_video` in transcoding service; `read_storage_object` in blob service |
| C2 | 6.1.3: decoding raw video | worker splits seeded bytes into source segment units | `decode_raw_video` in transcoding service |
| C3 | 6.1.4: encoding resolutions | worker produces bitrate-sized placeholder renditions | `encode_video_resolutions` in transcoding service |
| C4 | 6.1.5: generate segments and manifest | worker produces ordered segment objects and rendition descriptors | `generate_streaming_segments` in transcoding service |
| C5 | 6.1.6: generate thumbnail | worker generates placeholder preview object | `generate_video_thumbnail` in transcoding service |
| C6 | 6.1.7: store files | worker -> blob service | `store_transcoded_files` in transcoding service; `write_processed_object` in blob service |
| C7 | 6.1.8 / status update and DB sync | worker -> metadata service -> SQLite, Redis cache | `update_video_status` in transcoding service; `record_processing_video` in metadata service |

Workers consume different whole-video jobs concurrently. Segment distribution and
merge across workers from 7.1 are deferred; two workers do not imply one video is
transcoded in parallel. Files are committed to object storage before `live` is set.
C7 invalidates cached processing metadata; the next read must observe live state.
CDN objects remain cold until requested, following 3.1's explicit cache-miss path.

### D. Video search (4.2; 5.3; 6.3 indexing -> query parsing -> ranking)

Demo: `clients/demo_search.py`, after streaming.

| Step | Chapter step | Hop | Function |
| --- | --- | --- | --- |
| D1 | Push new/updated metadata asynchronously | metadata service -> Redis, after C7 | `publish_video_update` in metadata service |
| D2 | Indexing: consume update | Redis -> search service | `consume_video_update` in search service |
| D3 | Indexing: update document and term postings | search service -> in-memory inverted index | `index_video_metadata` in search service |
| D4 | Query parsing | client -> gateway -> search service | `forward_control_request` in gateway; `parse_search_query` in search service |
| D5 | Retrieve matching IDs | search service -> term postings | `find_matching_videos` in search service |
| D6 | Ranking/scoring | search service -> client via gateway | `rank_video_results` in search service |

For updates, remove the document's previous postings before adding its new terms.
Search exposes only live videos. The demo shows metadata becoming live before a
deliberately delayed indexing consumer makes it searchable, then verifies results.
This is indexing lag, with no implication of strong consistency across stores.

## Data model and access semantics

| Store | Keys, fields, and access pattern |
| --- | --- |
| `metadata.db`: `videos` | `video_id INTEGER PRIMARY KEY`; `channel_id`, `title`, `description`, `tags` (JSON text), `status`, `duration`, `upload_date`, `view_count`, `raw_file_url`, `thumbnail_url`, `resolution_urls` (JSON text), `manifest_url`, `trace_id`. Fetch/update by video ID. A fixed demo channel ID is an input, with no fabricated Users or Channels tables. |
| `objects.db`: `raw_parts` | Composite primary key `(video_id, part_number)`; BLOB `content`. Re-uploading a known part overwrites that part; completion reads `ORDER BY part_number`. Upload part size and playback segment duration are independent. |
| `objects.db`: `raw_videos` | `video_id PRIMARY KEY`, BLOB `content`; raw URL identifies this assembled object. |
| `objects.db`: `processed_objects` | `object_key TEXT PRIMARY KEY`, serialized typed object. Keys `videos/{video_id}/manifest`, `{resolution}/segment_{number}`, `thumbnail`; worker writes, CDN reads. |
| Redis Metadata Cache | `youtube:metadata:{video_id}` -> serialized `VideoMetadata`; cache-aside fill, delete on live-state change; one owner writes metadata. |
| Redis transcoding queue | `youtube:transcoding` list; `RPUSH` then competing `BLPOP` consumers `worker_1`, `worker_2`. Typed trace envelopes. FIFO claim order, concurrent completion order. A popped job is lost if its worker dies; acknowledgments and crash recovery are outside this demo. |
| Redis metadata update queue | `youtube:video_updates` list, one indexing consumer; typed `VideoMetadata` snapshot with trace envelope. FIFO updates within this single-owner prototype. |
| Search index | `documents[video_id]` plus `postings[term] -> set[video_id]`. Lowercase alphanumeric tokens; match all query terms; score by matched title terms, then `view_count`, then `video_id` for deterministic ties. Ranking formula is a demo assumption. |
| Edge caches | Per-process bounded LRU keyed by processed object path; no shared cache. Immutable keys once a video becomes live. Cache hit avoids origin HTTP. |

The chapter defines primary keys, but no queue partition or ordering guarantee.
Do not invent Kafka partition semantics for this workload. SQLite replaces cloud
blob persistence and SQL metadata separately, keeping ownership and access paths.

## Scale-down mapping

| Chapter quantity | Demo quantity | Relationship preserved |
| --- | --- | --- |
| 100,000 uploads/day vs 50 million views/day | Experiment load: 2 uploads, 1,000 simulated view requests | 500:1 read-to-upload skew; no claim of production throughput |
| Average video 500 MB | 256 KiB seeded raw payload; four 64 KiB upload parts | Chunk resume saves completed parts independently of playback segments |
| 240p, 480p, 720p, 1080p variants | Same four labels; demo rates 64, 128, 256, 512 Kibit/s | 1:2:4:8 byte sizes; rates are synthetic, not codec recommendations |
| 2-10-second streaming segments | Eight 2-second segments per video | A bitrate switch or seek occurs at a segment boundary |
| Many workers and geographic CDN locations | Two worker processes, two independent edge processes | Queue distribution and independent cache warmth |
| Large origin/edge latency gap | Configurable origin delay 80 ms; edge-hit delay 5 ms | Warm delivery avoids the slower origin path |
| Network speed varies by device and time | Seeded low -> high -> low bandwidth schedule | Same schedule for ABR and fixed-quality comparisons |
| Asynchronous search indexing | Configurable 0.5-second indexing delay | Live metadata can precede search visibility |

Rates and delays are chosen for observable local demos, not measured YouTube data.
The player models network transfer time as media bits / supplied bandwidth and adds
measured HTTP duration; it does not decode frames or wait for virtual playback time.
It uses this effective throughput with a safety margin, decreases
buffer by download duration, and increases it by segment duration after receipt.
Buffer underflow contributes to stall time; no actual frame decoder is involved.

## Proposed experiments

All comparisons use identical seeded payloads, request order, and bandwidth
schedules; both sides start with clean problem-owned state. Each prints one table.

1. **`upload_resume` (3.2):** interrupt after two of four parts. Whole-file restart
   vs resend only remaining parts; compare total upload bytes and requests.
2. **`edge_caching` (3.1, 6.2):** caching disabled vs enabled for the same skewed
   segment request sequence; compare origin GETs, origin bytes, hit ratio, and
   median/p95 latency. Reset both edge processes' caches between runs by restart.
3. **`adaptive_bitrate` (6.1, 6.2):** fixed 1080p vs adaptive selection under the
   same bandwidth schedule; compare stall seconds, completion time, and average
   selected bitrate. Do not compare unlike loads or count JSON overhead as media.
4. **`index_freshness` (6.3):** short vs long indexing delay for identical upload
   arrivals and search polls; compare live-to-searchable lag and temporary misses.

## Assumptions and out of scope

- Chapter step numbers in tables are section-local; source page numbers are not
  substituted for section numbers. The full chapter was reviewed, not just 3.1.
- The chapter lists no explicit out-of-scope features. The exclusions below are
  prototype scope decisions, subject to review at this design gate.
- Pre-signed URLs are represented by direct local upload URLs. They are not signed
  or expiring capabilities; auth, authorization, and TLS are omitted.
- Normalize the chapter's `Live`/`live` spelling to `live`; preserve its initial
  `processing` state instead of adding an `uploading` state from the archetype.
- The upload record is created during initiation, as 3.2's prose and 5.1 require.
  Enqueue happens only after multipart completion and explicit `/process`.
- The chapter alternates between `resolution_urls` and `transcoded_url`; use the
  schema's `resolution_urls`. Use `view_count` consistently despite API variants.
- The source mentions HLS and DASH without specifying player algorithms, formats,
  tokenization, ranking weights, or publication atomicity. Use the typed manifest,
  deterministic ranking, and simulated media described here. `target_formats`
  records `demo` so queue messages never claim actual HLS/DASH transcoding.
- CDN population is pull-on-miss per 3.1, rather than eager global replication
  inferred from the wording that the CDN automatically caches completed files.
- Nearest-edge selection is a client configuration, not real DNS/geolocation.
- Core scope excludes likes/comments/subscriptions from 1/5.4, personal ranking,
  captions, channel management, and watch history. These add CRUD or modeling
  without changing the upload, delivery, or inverted-index lesson.
- Follow-ups 7.1-7.3 are reviewed but limited to two whole-video workers and cache
  behavior: metadata sharding, segment-level worker fanout/merge, region failover,
  database replication, deduplication, and hot/warm/cold storage are deferred.
- Transcoding failure status is described in 3.2 but no failure experiment is
  proposed; no failed-state transition or automatic recovery is implemented.
- The package remains within the skill's 600-line budget excluding `tracing.py`.
  If readability cannot fit, return to a gate to cut scope before adding code.

## Left out on purpose

Production concerns outside the chapter's executable mechanism: account security,
content moderation and copyright enforcement, DRM, ads and monetization, live
broadcast ingest, real codec containers and frame rendering, thumbnail editing,
operational dashboards, generic retry policies, dead letters, queue reclamation,
transactional outbox, request idempotency, background cleanup schedulers,
pagination tokens, distributed locks, cache-coherence protocols, and Kubernetes.
Do not build these to make the demo appear production-ready.

## Tracing, verification, and gates

Use the unchanged tracing template and vocabulary. HTTP propagates trace headers;
queues carry typed trace envelopes; every origin/cache/store/worker hop logs.
One upload trace follows initiation, direct parts, queue dispatch, worker output,
and the live-state update. Each playback or search action gets its own trace.
Demos force sampling and end with `print_trace`; delays remain visible in elapsed
times. No runtime trace is available during this documentation-only phase.

After approval: scaffold with Python 3.13 and uv; install current packages; check
their installed APIs. Set the Makefile readability checker path to the actual
`.agents/skills/sd-prototype-builder/assets/check_readability.py` location (the
template currently points at absent `.claude/`). Keep all checker limits intact.
Run `make up-bg`, the implemented demo, `make down`, and `make check` at each code
gate; add streaming and search individually, then experiments, then `LEARN.md`.
Phase 1 checks are document/source review and `git diff --check`; `make check`
starts in Phase 2 when the Makefile and package exist. Never invent a trace to
fill the Phase 1 report. Commit only this folder on the user-selected branch.

Implementation decision: Redis lists replace the initially proposed Streams. The
chapter teaches queue decoupling without replay or acknowledgment mechanics. This
keeps the queue real while making its pop-on-claim failure limit explicit.
The gateway uses one `forward_control_request` function for all control routes;
processing and live writes currently share `record_processing_video`.

Streaming verification: `make demo` passes upload and streaming; the player verifies
MISS/HIT/MISS across independent edges and a quality rise/fall. Redis socket_timeout
is explicitly None because blocking queue consumers must survive idle periods.
