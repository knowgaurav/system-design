---
title: Google Maps
tags: [hld, case-study, geospatial, tiles, routing, graph, cdn]
difficulty: hard
last_revised:
---

# Google Maps

![[diagram-google-maps.excalidraw]]

> [!summary] 30-second answer
> Three systems share one map. **Looking:** the world is cut into squares per zoom level, built ahead and served by a CDN. **Finding:** a text search that also knows location. **Directions:** a road graph with shortcuts prepared ahead, so a route across a country checks thousands of roads, not millions. Moving phones report speeds, which update travel times.

## Scope

| In | Out | Quality targets |
|---|---|---|
| Map, places, directions, traffic, rerouting | Street photos, public transport, business tools | Squares <200 ms, routes ~1 s, 99.99% up |

## Numbers

| What | Working | Result |
|---|---|---|
| Squares served | 40B a day, peak 3× | ~1.4M/s |
| Squares at zoom z | 4^z | Zoom 15: ~1.1B |
| Road graph | ~1B roads × 100 B | ~100 GB, fits in memory when split |

Every zoom level has four times as many squares as the one before. So **don't build everything**: skip oceans, and create the deepest levels on demand.

## API and data

| Call | Notes |
|---|---|
| `GET /tiles/{version}/{z}/{x}/{y}` | Never changes, so cache for a year |
| `GET /places?q&lat&lng` | Text + distance + popularity |
| `GET /routes?from&to&mode` | Up to 3 choices |

- Object storage + CDN: squares
- Elasticsearch: places
- Memory, split by region: road graph
- Redis: speed now per road. Data warehouse: usual speeds

## The three paths

**Look:** phone works out which squares it needs → CDN → store only on a miss.

**Go:** snap start and end to roads → find path → add up time → turn-by-turn steps.

**Learn:** positions → match to roads → average speed per road → graph.

## Decisions to defend

| Choice | Over | Because |
|---|---|---|
| Squares built ahead | Draw per request | Turns 1.4M/s into file reads |
| Vector squares | Images | Smaller, sharp at any size, rotate, restyle, offline |
| New link per version | Clearing the CDN | Old squares simply stop being asked for |
| Shortcuts | Plain Dijkstra or A* | Seconds → milliseconds |
| Mix live and usual speed | Only live | You reach the far end an hour from now |

## Deep dive 1: routing

- **Dijkstra** spreads in all directions. **A\*** aims at the goal, but is still slow for long trips.
- **Regions with borders:** split the map. Inside each, work out the best paths between border points once. A long trip becomes: local roads → ready border paths → local roads.
- **Why regions and not one fixed set of shortcuts?** Traffic changes times. With regions, only the changed ones are recalculated, in seconds.
- Alternatives: penalise the best route's roads and search again. Keep only results that are really different and not much slower.

## Deep dive 2: traffic

- Phones send position, direction and speed, without a name attached.
- **Match to roads:** GPS is off by metres. Use the last few points and road connections, not just the nearest line.
- One slow car is not a jam. Wait for several phones, and ignore parked cars and walkers.
- Store "normal for Tuesday 08:00" and compare with now.
- **Reroute** when the new route saves clearly more time than the switch costs, or drivers will be sent back and forth. Spread drivers over several routes, or the side street becomes the next jam.

## Deep dive 3: finding places

- An index with text and location. "Cafe" means near me, "Eiffel Tower" doesn't.
- Rank by text match, distance, popularity and open now.
- Address → position (geocoding): split it into parts, match the street, estimate between house numbers.

## What if it breaks?

| Failure | What happens |
|---|---|
| CDN edge | Another edge. The phone still has recent squares |
| Live traffic | Usual speeds, and say so |
| Route service | The phone follows the stored route, and can do short rerouting itself |
| Bad map update | Go back to the previous version number |

## Depth by level

- **Mid:** squares and zoom, CDN, graph with Dijkstra or A*.
- **Senior:** shortcuts, map matching, vector squares, versions.
- **Staff:** shortcuts under changing traffic, effect of our own rerouting, privacy, disputed borders.

## Test yourself

> [!question]- Why can a square be cached for a year if roads change?
> The version is part of the link. A change creates a new link, so the old one is never wrong, just unused.

> [!question]- How does the phone know which squares to ask for?
> Zoom and position give x and y by a formula. No server call needed.

> [!question]- Why is plain A* not enough?
> For a 500 km trip it still opens a huge number of junctions, again for every user.

> [!question]- Everyone is sent to the same shortcut. What happens?
> It jams. Include the drivers already sent there when estimating its time, and share them out.

> [!question]- Would you use a graph database?
> Not for routing. A compact graph in memory with prepared shortcuts is far faster. Keep the master data in a normal database.
