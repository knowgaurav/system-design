---
title: Notification Service
tags: [hld, case-study, async, queues, retries, third-party]
difficulty: medium
last_revised:
---

# Notification Service

![[diagram-notification-service.excalidraw]]

> [!summary] 30-second answer
> Services send one event to one API. A decider checks the person's settings, quiet hours and limits, chooses channels, and puts one job per channel into separate queues by urgency. Senders fill in the template and hand it to outside providers, with repeats, circuit breakers and a second provider. Every attempt is recorded, and a key per notification and channel avoids doubles.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Push, mail, SMS, in-app, settings, templates, later sending, status | Texts, audiences, chat | Urgent in seconds, not lost, 17K/s |

## Numbers

| What | Working | Result |
|---|---|---|
| Messages | 50M × 5 | 250M/day, ~2,900/s |
| Peak | 1M in a minute | ~17K/s |
| Records | 250M × 1 KB | 250 GB/day, so delete or archive after some weeks |

## API and data

- `POST /notifications`: person, type, data, key, optional time → `202`
- `GET /inbox`: messages inside the app
- `PUT /settings`: per type and channel

| Store | Holds |
|---|---|
| PostgreSQL | Settings, templates, devices |
| Cassandra | Notifications, deliveries, inbox |
| Redis | Limits, settings cache, keys already seen |

Callers send **data, not text**. The template belongs to us, so wording and language can change without them.

## The path

event → saved → decider → queue by channel and urgency → sender → provider → status comes back.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Queue per channel and urgency | One | Slow SMS and mass mails can't block login codes |
| Decide late | Decide in the calling service | Settings may change until the moment of sending |
| Two providers for SMS | One | Outages are normal there |
| Key per notification + channel | Trust | Queues deliver twice now and then |

## Deep dive 1: repeating wisely

| Answer | Do |
|---|---|
| Timeout, `500`, `429` | Again after 1 s, 5 s, 30 s, 5 min, plus random |
| Unknown device, wrong address | Stop, delete the address |
| Unclear after timeout | May have been sent. Repeat login codes, don't repeat ads |

- After the last try: separate list and alarm.
- Each message has a **latest useful time**. A code after 10 minutes is worse than none.

## Deep dive 2: not annoying people

- Required types (security, invoice) ignore most settings. The law asks for an "unsubscribe" in marketing mails.
- Limits per person and day, by type.
- Quiet hours in **their** time zone: keep and send in the morning.
- Bundle: wait 1–5 minutes, then one message for many events.
- Fall back in steps: push → not opened after 10 minutes → mail.

## Deep dive 3: one message to 50 million

1. The request names an audience, not 50M IDs.
2. A job splits it into parts of 1,000 people.
3. Parts go into the lowest-priority queue at a steady speed.
4. Progress per part is saved, so it can be stopped and continued.

Providers have limits, and your own app will be flooded by everyone who taps. So slow is good.

## What does "delivered" mean?

- Handed over ≠ delivered ≠ seen.
- Push: Apple and Google say "accepted". Only the app can report "opened".
- Mail: bounces and complaints come back later. Too many hurt your reputation, so act on them.

## What if it breaks?

| Failure | What happens |
|---|---|
| Provider | Circuit breaker, second provider |
| Sender crashes while sending | Status stayed "sending": check or repeat, depending on type |
| Settings store | Use the cached copy. For marketing: better not send |
| Queue overflows | Drop old marketing first |

## Depth by level

- **Mid:** API, queues, senders, settings.
- **Senior:** repeats, doubles, urgency, providers.
- **Staff:** mass sending, reputation, laws, cost per channel, measuring annoyance.

## Test yourself

> [!question]- Can you promise "exactly once" to the phone?
> No. A provider's answer can get lost. We reduce doubles with keys, and the app can hide a repeated ID.

> [!question]- Why save before accepting?
> The caller relies on `202`. After that a crash must not lose the message.

> [!question]- Someone switches off mails while 3 are waiting. What happens?
> The sender checks once more just before sending, so they are dropped.

> [!question]- Why must SMS senders and push senders be separate?
> SMS providers are slow. Waiting threads would use up everything that push needs.

> [!question]- How do you test a new template?
> To yourself, then 1% of people, watch opens and complaints, then all.
