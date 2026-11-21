---
title: Reddit
tags: [hld, case-study, extras, feed, ranking, voting, tree]
difficulty: medium
last_revised:
---

# Reddit

![[diagram-reddit.excalidraw]]

> [!summary] 30-second answer
> Each vote is one row per person and post, so it can be changed but not doubled. Votes go through a stream, a worker adds them up and moves the post in a sorted list per community. The hot score mixes votes on a log scale with the time of posting, so it only changes when someone votes. The home feed merges the lists of your communities when you open it. Comments are a tree, stored with their path.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Communities, posts, comments, votes, sorting, home feed | Chat, ads, moderation | <300 ms, one vote each, counts seconds old |

## Numbers

| What | Working | Result |
|---|---|---|
| Pages | 50M × 20, peak 3× | ~35K/s, many without login |
| Votes | 100M a day | ~1,200/s |
| Posts, comments | 1M and 10M a day | ~12/s and ~120/s |

## API and data

- `GET /r/{name}/hot`, `GET /home`, `GET /posts/{id}/comments`
- `PUT /posts/{id}/vote` with `1`, `0` or `-1`: the wanted state, so repeating is harmless
- `votes`: user + post (key), value
- `posts`: totals up and down, hot score. `comments`: post, path, totals
- Redis: sorted list per community and sorting

## The two paths

**Vote:** save the row → event → add up → new score → list and totals.

**Read:** list → 25 IDs → load details in one go → page. Without login: straight from the CDN.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Hot score with fixed time part | Score that sinks with age | Nothing has to be recalculated just because time passes |
| Home feed on opening | Push to members | Communities have millions of members, a person follows some dozens |
| Path in each comment | Parent only | A tree with one query |

## Deep dive 1: ranking

`hot = log10(max(|up − down|, 1)) × sign + posted_seconds / 45,000`

- 45,000 s = 12.5 h. **Ten times more votes make up for 12.5 hours.**
- Example: 1,000 votes, 14 h old: 3.0. 100 votes, new: 2.0 + 1.12 = 3.12, so it is higher.
- **Best** (comments): the lower end of what is likely (Wilson score). 5 of 5 gives 0.57, 90 of 100 gives 0.83.
- **Rising:** votes per minute in the last hour. **Top:** the plain sum in a period.

## Deep dive 2: comment trees

| Way | Reading | Moving or adding |
|---|---|---|
| Parent ID only | One query per level | Easy |
| **Path `04/11/02`** | One query, sorted by path | Easy to add |
| Closure table | Fast, any part | Many extra rows |

- Load all IDs and scores of a post, build the tree in memory, send the best 200.
- Sort brothers by "best", cut deep branches with "continue this thread".
- Cache the finished tree for ~30 s for each sorting.

## Deep dive 3: votes at scale

- A worker collects per post for a second and writes once.
- Your own vote is shown at once in the app.
- A total can always be recalculated from the rows. A nightly job repairs differences.
- Fake votes: weight 0 for suspicious accounts, without telling them.

## What if it breaks?

| Failure | What happens |
|---|---|
| Redis | Lists rebuilt from recent posts |
| Worker | Votes are stored, order stands still |
| Giant thread | Longer cache, only top comments live |
| Database | Reading from cache, writing pauses |

## Depth by level

- **Mid:** tables, votes, sorted lists.
- **Senior:** hot formula, tree, totals from a stream.
- **Staff:** manipulation, several sortings and periods, very large events.

## Test yourself

> [!question]- Why a logarithm for votes?
> The first 10 votes say more than votes 1,001 to 1,010. And giants don't stay on top forever.

> [!question]- Why isn't Instagram's push model used here?
> A post would have to be copied to millions of members. Merging 50 short lists is quick.

> [!question]- How is "hot" for the home feed built?
> Take the top of each community's list, merge by score, and limit how many come from one.

> [!question]- A person changes from +1 to −1. What does the event say?
> Old and new value, or simply −2. Never "one more down vote", or the old one stays.

> [!question]- Why keep the row of a deleted comment?
> Its replies need a parent. Only text and name are removed.
