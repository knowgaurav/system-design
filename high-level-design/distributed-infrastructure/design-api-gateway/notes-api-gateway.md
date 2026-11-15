---
title: API Gateway
tags: [hld, case-study, infrastructure, routing, security, resilience]
difficulty: medium
last_revised:
---

# API Gateway

![[diagram-api-gateway.excalidraw]]

> [!summary] 30-second answer
> A layer of equal, stateless servers in front of all services. Each request is matched to a route, its token is checked locally, its limit is counted in Redis, and it is forwarded to a healthy server with a time limit. Rules are pushed into memory, so the gateway keeps working when the control panel is down. Circuit breakers stop one sick service from hurting the rest.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Routing, login check, limits, protection, logs | Business logic, service-to-service calls | <20 ms added, 100K/s, 99.99%, live rule changes |

## Numbers

| What | Working | Result |
|---|---|---|
| Traffic | 100K/s × 15 KB | 1.5 GB/s |
| Servers | 100K ÷ 10K each, + spare for one lost zone | ~15 |
| Downtime | 0.01% of a year | ~52 minutes, for **everything behind it** |

## Data

- **Route:** path, methods, target service, login rule, limit, time limit, retries
- **Service list:** healthy addresses, updated by health checks
- **Counters:** Redis
- Route rules live in a database with versions, and each gateway holds a full copy in memory

## Order of the checks

1. End HTTPS, give the request an ID
2. Find the route (`404` if none)
3. Who is it? (`401`)
4. Allowed? (`403`)
5. Too often? (`429`)
6. Breaker open? (`503`)
7. Forward, wait at most the time limit (`504`)
8. Log in the background

**Cheap refusals first.** Limit unknown callers by address before step 3, so false logins can't overload it.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Check tokens locally | Ask the login service | One less call per request, one less thing to fail |
| Rules pushed to memory | Read from the database | Speed, and independence |
| Stateless copies | Sticky sessions | Any server can go at any time |
| Logs in the background | Write while waiting | Logging must never slow requests |

## Deep dive 1: login

| Kind | Good | Weak |
|---|---|---|
| Signed token (JWT) | Checked with a public key, no call | Can't be taken back before it ends |
| Opaque token | Can be ended at once | Needs a lookup, so cache it |
| API key | Simple for partners | Store only its hash, let them swap it |

Short life (5–15 minutes) plus a small "blocked" list in memory solves most of the first weakness.

The gateway checks **who you are**. Whether order 81 is yours is a question for the order service.

## Deep dive 2: when a service is sick

- **Time limit** on every call. Without it, waiting requests use up all connections.
- **Bulkhead:** a fixed share of connections per service. One slow service can't take all.
- **Circuit breaker:** closed → too many errors → open (fail at once) → after 30 s one test → closed again.
- **Retries:** only for requests that are safe to repeat, once, with a random pause, and only while less than ~10% of calls are retries.

## Deep dive 3: changing rules safely

- Rules are versioned files, reviewed like code.
- Send the new version to one copy, watch errors, then to all.
- A gateway refuses a version that doesn't pass its own checks and keeps the old one.
- The same mechanism sends 5% of traffic to a new version of a service.

## What if it breaks?

| Failure | What happens |
|---|---|
| One copy | Balancer removes it |
| Control panel | Nothing for running traffic. Only changes wait |
| Redis | Allow, with rough local limits |
| Service list is old | A failed call tries another address |

## Depth by level

- **Mid:** routing, login, limits, several copies.
- **Senior:** breaker, time limits, local rules, token types.
- **Staff:** ownership by teams, one gateway or several, regions, cost against a service mesh.

## Test yourself

> [!question]- Load balancer or gateway: what's the difference?
> A balancer spreads traffic over equal servers. A gateway understands the request and decides by path, caller and rules.

> [!question]- Someone leaves the company. Their token is valid for 10 more minutes. Now what?
> Put the token or user on the blocked list, which every gateway holds in memory.

> [!question]- Why are retries dangerous?
> A slow service gets even more requests. Three layers with three tries each make 27.

> [!question]- Should the gateway join answers from five services?
> Better in a separate small service for that app. Otherwise business logic creeps in.

> [!question]- How do you avoid one gateway being a single point of failure?
> Many equal copies in several zones, no state, and rules in memory.
