---
title: Email Service
tags: [hld, case-study, extras, email, smtp, queue, search, spam]
difficulty: hard
last_revised:
---

# Email Service

![[diagram-email-service.excalidraw]]

> [!summary] 30-second answer
> Receiving: a mail server takes the mail by SMTP, saves it, and only then says "accepted". Workers check for spam, sort it into the mailbox and index it. Sending: into an outbox, and a sender tries for days if the other side is down. A mailbox lives together on one database part, texts and attachments in object storage. SPF, DKIM and DMARC show who really sent a mail.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Send, receive, folders, threads, search, attachments, spam | Calendar, chat | Nothing lost, <300 ms to open, new mail in seconds |

## Numbers

| What | Working | Result |
|---|---|---|
| Arriving | 4B a day | ~46K/s |
| New data | 4B × 50 KB | 200 TB a day before removing doubles and spam |
| Spam | about half | Refuse as early as possible |

## API and data

- App: `POST /messages`, `GET /threads`, `GET /search`, `GET /changes?after=`
- Between companies: SMTP. The receiver of a domain is found by its MX record in DNS
- Record: mailbox (partition) + time, from, subject, labels, read, place of the text
- Labels instead of folders: one mail can be in several

## The two paths

**Receive:** connect → known bad address? refuse → take the mail → **save** → `250` → spam check → mailbox → index → tell the open apps.

**Send:** outbox → sign → find MX → deliver → else wait and repeat.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Accept only after saving | Before | The other side deletes its copy after `250` |
| Mailbox on one part | Spread over many | List, count and search in one place |
| Outbox by target domain | One queue | A slow target shouldn't stop all others |
| Attachments stored by hash | One copy per person | Same file for 500 people: once |

## Deep dive 1: spam and fakes

- **SPF:** servers allowed to send for a domain. **DKIM:** signature. **DMARC:** what to do if both don't match the visible sender.
- Then reputation of address and domain, links, and a model on the content.
- Clear cases are refused at once, doubtful ones go to the spam folder. A lost real mail is worse than a seen spam mail.
- "This is spam" clicks teach the model.

## Deep dive 2: sending well

| Answer | Meaning | What we do |
|---|---|---|
| `250` | Accepted | Done |
| `4xx` | Not now | Again after minutes, then hours |
| `5xx` | Never | Tell the sender |

- Few connections per target, or they block us.
- New sending addresses start slowly to build trust.

## Deep dive 3: sync and search

- Each mailbox has a change counter. The app asks "what is new after 77120?".
- A small push only says "something is new".
- Search index per mailbox, updated after delivery. Old, unused mailboxes can have a cheap index.

## What if it breaks?

| Failure | What happens |
|---|---|
| Receiver crashes before `250` | The other side repeats |
| Crash after saving, before `250` | Repeats too. Remove doubles by Message-ID |
| Data centre lost | Mailbox copy in another region takes over |
| Search | Reading and sending go on |

## Depth by level

- **Mid:** SMTP in and out, storage, queue.
- **Senior:** repeats, spam steps, search, sync.
- **Staff:** reputation, region failure, storage cost, laws about keeping mail.

## Test yourself

> [!question]- Why does an email sometimes take 10 minutes?
> The receiver said "later" (often on purpose for unknown senders), and we wait before repeating.

> [!question]- How are mails grouped to a thread?
> By the `References` and `In-Reply-To` headers, with the subject as a weak help.

> [!question]- Why not check spam before saving?
> Cheap checks yes. Slow ones would keep the connection open and lose mail in a crash.

> [!question]- Can we take back a sent mail?
> Not after delivery to a foreign server. "Undo" is simply waiting 10 seconds before sending.

> [!question]- When may a shared attachment be deleted?
> When no mail points to it any more. Count references and clean up later.
