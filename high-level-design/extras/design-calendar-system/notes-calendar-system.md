---
title: Calendar System
tags: [hld, case-study, extras, recurrence, time-zones, scheduling, sync]
difficulty: medium
last_revised:
---

# Calendar System

![[diagram-calendar-system.excalidraw]]

> [!summary] 30-second answer
> A repeating event is one row with a rule. The dates are worked out for the week someone looks at, and odd dates are saved as exceptions. Times are stored as local time plus zone, as clocks and laws change. Each change goes out as an event: to invitations, to ready "busy times", and to a reminder list for the next 24 hours. Phones ask only for changes since a number.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Events, repeating, guests, free/busy, reminders | Video, tasks | Week <200 ms, reminder ±10 s, right in each zone |

## Numbers

| What | Working | Result |
|---|---|---|
| Views | 100M × 10 a day, peak 5× | ~58K/s |
| Data | 100M × 20 events × 1 KB | 2 TB: small |
| Reminders | Together at full hours | The real peak |

## API and data

- `POST /events`, `PATCH /events/{id}?scope=this|following|all`
- `GET /events?from=&to=`, `GET /changes?after=`
- `events`: calendar (partition), local start, zone, length, rule (RRULE), version
- `exceptions`: event + original date → moved or deleted
- `guests`: event + person → yes, no, maybe

## The two paths

**Show a week:** single events in the range + rules that may touch it → work out dates → apply exceptions → sort.

**Change:** version okay? → save → event → invitations, busy times, reminders, other devices.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Rule + exceptions | A row per date | One change = one row, no end needed |
| Local time + zone | UTC only | 10:00 stays 10:00 when clocks change |
| Busy times prepared | Reading 20 calendars | Quick, and shows no private details |

## Deep dive 1: change a repeating event

| Choice of user | What is saved |
|---|---|
| Only this one | An exception for the original date |
| This and later | Old rule ends the day before, new event starts |
| All | The rule itself. Decide what happens to exceptions |

## Deep dive 2: time zones

- Berlin, 10:00: 22 March 2027 = 09:00 UTC, 29 March = 08:00 UTC.
- Single past events may also have UTC saved, for quick searching.
- If a country changes its rules: calculate saved UTC values again.
- All-day events have a date and **no** zone. A birthday isn't moved by flying.

## Deep dive 3: reminders

- Each hour: work out what is due in the next 24 h, put it in a list sorted by time.
- Workers take what is due. Key: event + date + device, so nothing comes twice.
- Changed event: remove the old entry, or compare the version before sending.
- 9:00 peak: prepare messages some minutes before, send from many workers.

## Deep dive 4: find a time

- Busy times of all as sorted lists, join them, the gaps are free.
- Rooms: the database forbids overlapping (exclusion rule), so no double booking.

## What if it breaks?

| Failure | What happens |
|---|---|
| Kafka | Events are saved, invitations and reminders come later |
| Reminder worker | Another one goes on with the list |
| Phone offline | Shows its copy, reminds by itself |
| Two changes at once | Version check → question to the second person |

## Depth by level

- **Mid:** tables, range query, reminders.
- **Senior:** rules, exceptions, zones, sync.
- **Staff:** other systems (iCalendar, CalDAV), peak at 9:00, very large organisations.

## Test yourself

> [!question]- How do you find old rules that touch this week?
> Save the start and end of each rule (or "no end") and search for overlap with the week.

> [!question]- 02:30 on the night the clocks go forward. What now?
> This time doesn't exist. Common choice: move to 03:30, and use the same rule everywhere.

> [!question]- What do guests from another company get?
> An email with an iCalendar file. Their answer comes back by email and is read automatically.

> [!question]- Copy for each guest or one shared event?
> Inside one system: one event, and a row with the answer per guest. For outsiders a copy.

> [!question]- What may a colleague see?
> Only "busy", unless I share more. So busy times are stored apart from titles.
