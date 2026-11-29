# High-Level Design (HLD)

Revision notes and architecture diagrams for system design interview problems: scope, estimates, trade-offs, deep dives and failure cases.

← [Back to Repository Overview](../README.md)

---

## Index

55 problems in 10 topics.

### Read-Heavy Systems

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [URL Shortener](./read-heavy-systems/design-url-shortener/notes-url-shortener.md) | Easy | Read-heavy, caching, ID generation | [Open](./read-heavy-systems/design-url-shortener/diagram-url-shortener.excalidraw) |
| [Search Autocomplete](./read-heavy-systems/design-search-autocomplete-system/notes-search-autocomplete-system.md) | Easy | Read-heavy, trie, batch pipeline | [Open](./read-heavy-systems/design-search-autocomplete-system/diagram-search-autocomplete-system.excalidraw) |

### Real-Time Communication

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [WhatsApp](./real-time-communication/design-whatsapp/notes-whatsapp.md) | Medium | Real-time, WebSocket, messaging, fan-out | [Open](./real-time-communication/design-whatsapp/diagram-whatsapp.excalidraw) |
| [Live Comments](./real-time-communication/design-live-comments/notes-live-comments.md) | Medium | Real-time, SSE, pub/sub, fan-out | [Open](./real-time-communication/design-live-comments/diagram-live-comments.excalidraw) |
| [Google Docs](./real-time-communication/design-google-docs/notes-google-docs.md) | Hard | Real-time, collaboration, operational transform, CRDT | [Open](./real-time-communication/design-google-docs/diagram-google-docs.excalidraw) |

### Social Media Systems

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [Instagram](./social-media-systems/design-instagram/notes-instagram.md) | Medium | Social, media upload, fan-out, CDN | [Open](./social-media-systems/design-instagram/diagram-instagram.excalidraw) |
| [Facebook News Feed](./social-media-systems/design-fb-news-feed/notes-fb-news-feed.md) | Medium | Social, feed, ranking, fan-out | [Open](./social-media-systems/design-fb-news-feed/diagram-fb-news-feed.excalidraw) |
| [Tinder](./social-media-systems/design-tinder/notes-tinder.md) | Medium | Social, geospatial, matching, write-heavy | [Open](./social-media-systems/design-tinder/diagram-tinder.excalidraw) |

### Media Streaming and Delivery

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [YouTube](./media-streaming-and-delivery/design-youtube/notes-youtube.md) | Medium | Video, transcoding, adaptive streaming, CDN | [Open](./media-streaming-and-delivery/design-youtube/diagram-youtube.excalidraw) |
| [Netflix](./media-streaming-and-delivery/design-netflix/notes-netflix.md) | Medium | Video, CDN, adaptive streaming, availability | [Open](./media-streaming-and-delivery/design-netflix/diagram-netflix.excalidraw) |
| [Google Drive](./media-streaming-and-delivery/design-google-drive/notes-google-drive.md) | Medium | Storage, sync, chunking, deduplication | [Open](./media-streaming-and-delivery/design-google-drive/diagram-google-drive.excalidraw) |

### Location-Based Services

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [Airbnb](./location-based-services/design-airbnb/notes-airbnb.md) | Medium | Booking, geospatial, search, transactions | [Open](./location-based-services/design-airbnb/diagram-airbnb.excalidraw) |
| [Food Delivery Service](./location-based-services/design-food-delivery-service/notes-food-delivery-service.md) | Medium | Geospatial, state machine, real-time, matching | [Open](./location-based-services/design-food-delivery-service/diagram-food-delivery-service.excalidraw) |
| [Uber](./location-based-services/design-uber/notes-uber.md) | Hard | Geospatial, matching, real-time, locking | [Open](./location-based-services/design-uber/diagram-uber.excalidraw) |
| [Google Maps](./location-based-services/design-google-maps/notes-google-maps.md) | Hard | Geospatial, tiles, routing, graph, CDN | [Open](./location-based-services/design-google-maps/diagram-google-maps.excalidraw) |

### Search and Ranking

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [Web Crawler](./search-and-ranking/design-web-crawler/notes-web-crawler.md) | Medium | Crawling, queues, bloom filter, politeness | [Open](./search-and-ranking/design-web-crawler/diagram-web-crawler.excalidraw) |
| [Real-Time Leaderboard](./search-and-ranking/design-leaderboard/notes-leaderboard.md) | Medium | Ranking, Redis, fan-out, WebSocket | [Open](./search-and-ranking/design-leaderboard/diagram-leaderboard.excalidraw) |
| [Top K](./search-and-ranking/design-top-k/notes-top-k.md) | Hard | Stream processing, heavy hitters, sliding window | [Open](./search-and-ranking/design-top-k/diagram-top-k.excalidraw) |
| [Google Search](./search-and-ranking/design-google-search/notes-google-search.md) | Hard | Search, inverted index, ranking, scatter gather | [Open](./search-and-ranking/design-google-search/diagram-google-search.excalidraw) |
| [Ad Click Aggregator](./search-and-ranking/design-ad-click-aggregator/notes-ad-click-aggregator.md) | Hard | Stream processing, exactly once, OLAP, reconciliation | [Open](./search-and-ranking/design-ad-click-aggregator/diagram-ad-click-aggregator.excalidraw) |

### Bookings and Payments

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [Amazon](./bookings-and-payments/design-amazon/notes-amazon.md) | Medium | E-commerce, inventory, saga, caching | [Open](./bookings-and-payments/design-amazon/diagram-amazon.excalidraw) |
| [Payment System](./bookings-and-payments/design-payment-system/notes-payment-system.md) | Hard | Payments, idempotency, ledger, reconciliation | [Open](./bookings-and-payments/design-payment-system/diagram-payment-system.excalidraw) |
| [Flash Sale](./bookings-and-payments/design-flash-sale/notes-flash-sale.md) | Hard | High traffic, inventory, queue, Redis | [Open](./bookings-and-payments/design-flash-sale/diagram-flash-sale.excalidraw) |
| [Online Auction](./bookings-and-payments/design-online-auction-system/notes-online-auction-system.md) | Medium | Bidding, concurrency, ordering, real-time | [Open](./bookings-and-payments/design-online-auction-system/diagram-online-auction-system.excalidraw) |
| [Movie Booking](./bookings-and-payments/design-movie-booking-system/notes-movie-booking-system.md) | Medium | Booking, concurrency, transactions, real-time | [Open](./bookings-and-payments/design-movie-booking-system/diagram-movie-booking-system.excalidraw) |
| [Stock Exchange](./bookings-and-payments/design-stock-exchange/notes-stock-exchange.md) | Hard | Low latency, matching engine, sequencer, event sourcing | [Open](./bookings-and-payments/design-stock-exchange/diagram-stock-exchange.excalidraw) |

### Distributed Infrastructure

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [API Gateway](./distributed-infrastructure/design-api-gateway/notes-api-gateway.md) | Medium | Infrastructure, routing, security, resilience | [Open](./distributed-infrastructure/design-api-gateway/diagram-api-gateway.excalidraw) |
| [Rate Limiter](./distributed-infrastructure/design-rate-limiter/notes-rate-limiter.md) | Medium | Infrastructure, token bucket, Redis, concurrency | [Open](./distributed-infrastructure/design-rate-limiter/diagram-rate-limiter.excalidraw) |
| [Distributed Cache](./distributed-infrastructure/design-distributed-cache/notes-distributed-cache.md) | Medium | Infrastructure, caching, sharding, eviction | [Open](./distributed-infrastructure/design-distributed-cache/diagram-distributed-cache.excalidraw) |
| [Object Storage](./distributed-infrastructure/design-object-storage/notes-object-storage.md) | Hard | Infrastructure, storage, erasure coding, durability | [Open](./distributed-infrastructure/design-object-storage/diagram-object-storage.excalidraw) |
| [Message Queue](./distributed-infrastructure/design-messaging-queue/notes-messaging-queue.md) | Hard | Infrastructure, log, partitioning, replication | [Open](./distributed-infrastructure/design-messaging-queue/diagram-messaging-queue.excalidraw) |

### Asynchronous Processing

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [LeetCode](./asynchronous-processing/design-leetcode/notes-leetcode.md) | Medium | Async, sandbox, queue, leaderboard | [Open](./asynchronous-processing/design-leetcode/diagram-leetcode.excalidraw) |
| [Notification Service](./asynchronous-processing/design-notification-service/notes-notification-service.md) | Medium | Async, queues, retries, third party | [Open](./asynchronous-processing/design-notification-service/diagram-notification-service.excalidraw) |
| [Job Scheduler](./asynchronous-processing/design-job-scheduler/notes-job-scheduler.md) | Medium | Async, scheduling, locking, fault tolerance | [Open](./asynchronous-processing/design-job-scheduler/diagram-job-scheduler.excalidraw) |
| [Monitoring and Alerting](./asynchronous-processing/design-monitoring-and-alerting-system/notes-monitoring-and-alerting-system.md) | Medium | Async, time series, observability, alerting | [Open](./asynchronous-processing/design-monitoring-and-alerting-system/diagram-monitoring-and-alerting-system.excalidraw) |

### Extras

| Problem | Difficulty | Key concepts | Diagram |
|---|---|---|---|
| [Pastebin](./extras/design-pastebin/notes-pastebin.md) | Easy | Read-heavy, object storage, expiry | [Open](./extras/design-pastebin/diagram-pastebin.excalidraw) |
| [Slack](./extras/design-slack/notes-slack.md) | Hard | Real-time, messaging, fan-out, multi-tenant | [Open](./extras/design-slack/diagram-slack.excalidraw) |
| [Zoom](./extras/design-zoom/notes-zoom.md) | Hard | Real-time, WebRTC, SFU, UDP | [Open](./extras/design-zoom/diagram-zoom.excalidraw) |
| [TikTok](./extras/design-tiktok/notes-tiktok.md) | Hard | Video, recommendation, feed, stream processing | [Open](./extras/design-tiktok/diagram-tiktok.excalidraw) |
| [Reddit](./extras/design-reddit/notes-reddit.md) | Medium | Feed, ranking, voting, tree | [Open](./extras/design-reddit/diagram-reddit.excalidraw) |
| [Spotify](./extras/design-spotify/notes-spotify.md) | Medium | Streaming, CDN, recommendation, event pipeline | [Open](./extras/design-spotify/diagram-spotify.excalidraw) |
| [Email Service](./extras/design-email-service/notes-email-service.md) | Hard | Email, SMTP, queue, search, spam | [Open](./extras/design-email-service/diagram-email-service.excalidraw) |
| [Twitch](./extras/design-twitch/notes-twitch.md) | Hard | Live streaming, HLS, CDN, chat, fan-out | [Open](./extras/design-twitch/diagram-twitch.excalidraw) |
| [News Aggregator](./extras/design-news-aggregator/notes-news-aggregator.md) | Medium | Ingestion, deduplication, ranking, feed | [Open](./extras/design-news-aggregator/diagram-news-aggregator.excalidraw) |
| [Shopify](./extras/design-shopify/notes-shopify.md) | Hard | Multi-tenant, sharding, e-commerce, isolation | [Open](./extras/design-shopify/diagram-shopify.excalidraw) |
| [Digital Wallet](./extras/design-digital-wallet/notes-digital-wallet.md) | Hard | Ledger, transactions, idempotency, consistency | [Open](./extras/design-digital-wallet/diagram-digital-wallet.excalidraw) |
| [Load Balancer](./extras/design-load-balancer/notes-load-balancer.md) | Medium | Networking, availability, health check, routing | [Open](./extras/design-load-balancer/diagram-load-balancer.excalidraw) |
| [Key-Value Store](./extras/design-key-value-store/notes-key-value-store.md) | Hard | Consistent hashing, quorum, replication, LSM tree | [Open](./extras/design-key-value-store/diagram-key-value-store.excalidraw) |
| [CDN](./extras/design-cdn/notes-cdn.md) | Hard | Caching, edge, anycast, invalidation | [Open](./extras/design-cdn/diagram-cdn.excalidraw) |
| [Time Series Database](./extras/design-time-series-database/notes-time-series-database.md) | Hard | Time series, compression, storage engine, downsampling | [Open](./extras/design-time-series-database/diagram-time-series-database.excalidraw) |
| [Locking Service](./extras/design-locking-service/notes-locking-service.md) | Hard | Distributed lock, consensus, lease, fencing | [Open](./extras/design-locking-service/diagram-locking-service.excalidraw) |
| [Likes Counting System](./extras/design-likes-counting-system/notes-likes-counting-system.md) | Medium | Counters, hot key, stream processing, idempotency | [Open](./extras/design-likes-counting-system/diagram-likes-counting-system.excalidraw) |
| [CI/CD Pipeline](./extras/design-cicd-pipeline/notes-cicd-pipeline.md) | Hard | Job queue, isolation, deployment, orchestration | [Open](./extras/design-cicd-pipeline/diagram-cicd-pipeline.excalidraw) |
| [Calendar System](./extras/design-calendar-system/notes-calendar-system.md) | Medium | Recurrence, time zones, scheduling, sync | [Open](./extras/design-calendar-system/diagram-calendar-system.excalidraw) |
| [Online Chess](./extras/design-chess/notes-chess.md) | Medium | Real-time, matchmaking, game state, WebSocket | [Open](./extras/design-chess/diagram-chess.excalidraw) |
