---
title: Slack
tags: [hld, case-study, extras, real-time, messaging, fan-out, multi-tenant]
difficulty: hard
last_revised:
---

# Slack

![[diagram-slack.excalidraw]]

> [!summary] 30-second answer
> A message is stored once per channel with a rising number. It is pushed fully only to people who have the channel open, others get a tiny "has news" signal, and people who are away load it later. Unread is the difference of two numbers. Search, alerts and other work happen afterwards from an event stream. Every query is limited to one company.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Channels, direct messages, threads, unread, search, alerts | Calls, apps, file editing | <500 ms, same order for all, companies apart, 99.99% up |

## Numbers

| What | Working | Result |
|---|---|---|
| Messages | 20M × 50 | 1B/day, ~12K/s, peak ~35K/s |
| Connections | assumed half of 20M | 10M, ~100 gateways |
| Worst channel | 100K members, 2% looking | 2K full pushes instead of 100K |

## How is it different from WhatsApp?

| | WhatsApp | Slack |
|---|---|---|
| Group size | Up to 500 here | 100K |
| Delivery | To every device | Loaded when needed |
| History | On the phone too | On the server, searchable |
| Receipts | Per person | Only "read up to" |

## API and data

- `messages`: `channel_id` (partition), `number`, user, text, `thread_id`
- `members`: channel + user
- `read_state`: user + channel → last read number
- Users, companies, rights: PostgreSQL. Files: S3 with signed links

## The two paths

**Send:** member? → next number → save → publish → gateways → devices. Event → search, alerts.

**Come back:** list of channels with last and read numbers → bold names → load only the opened channel.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Store once | A copy per member | Writes would grow with the size of the channel |
| Rising number per channel | Time stamp | Clear order, and gaps show missing messages |
| Split by channel | By company | One giant company would overload a server |
| Two kinds of push | Everything to everyone | Most channels are not on the screen |

## Deep dive 1: order

- One server at a time gives the numbers for a channel (or an atomic counter does).
- The device sees 8841 after 8839 → asks for 8840.
- The sender shows the message at once in grey, and moves it to its place when the number arrives.
- `client_id` prevents doubles after a repeat.

## Deep dive 2: search

- Index per message: text, channel, user, time, company.
- Rights at search time: only channels the person is in **now**.
- Split by company, large ones by month too. New messages appear within seconds.

## Deep dive 3: alerts and companies

- Alert only for mention, direct message or chosen words, and only if no device is active. Wait 30 seconds, as people often read it on the computer.
- **Companies apart:** `workspace_id` in every key and query, checked in one common layer. Large customers may get their own database.
- Presence: tell only people who currently see that person's name.

## What if it breaks?

| Failure | What happens |
|---|---|
| Gateway | Reconnect with random delay, load after the last number |
| Pub/Sub | Messages are stored. Devices ask every few seconds |
| Search | Chat works, results are missing for a while |
| Huge `@channel` | Question before sending, alerts in portions |

## Depth by level

- **Mid:** store, connect, publish.
- **Senior:** large channels, unread, order, search rights.
- **Staff:** Monday morning, tenant isolation, data rules per country, edits and deletions everywhere.

## Test yourself

> [!question]- Why no list of unread messages per person?
> For 100K members each message would be 100K writes. Two numbers say the same.

> [!question]- Someone leaves a private channel. What must change?
> The gateway ends the subscription at once, and history and search refuse from then on.

> [!question]- Is the number of unread always right?
> Own and deleted messages can make it a bit too high. For "bold or not" it is enough.

> [!question]- How do edits reach everyone?
> As an event with the same number and a higher version. The device replaces the text.

> [!question]- Why save before publishing?
> Otherwise people could answer a message that disappears after a reload.
