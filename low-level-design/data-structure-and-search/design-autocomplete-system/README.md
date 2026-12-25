# Design Autocomplete System

> **Track:** Low-Level Design · **Stack:** Java 25 · **Key Concepts:** `Trie`, `Strategy Pattern`, `Builder Pattern`, `ReentrantReadWriteLock`, `Fuzzy Search (Levenshtein)`, `Sharding + Prefix Cache`

An extensible, interview-ready **Autocomplete (Typeahead) System** in Java 25 built on a prefix `Trie` with pluggable ranking strategies (frequency, alphabetical, personalized, recency-decayed), read-write concurrency, typo-tolerant fuzzy search, and first-letter sharding with selective prefix cache invalidation.

← [Back to Low-Level Design](../../README.md)

---

## Design Overview

```mermaid
classDiagram
    class TrieNode {
        -Map~Character, TrieNode~ children
        -boolean endOfWord
        -int frequency
        +incrementFrequency() void
    }

    class Trie {
        -TrieNode root
        +insert(String word) void
        +searchPrefix(String prefix) TrieNode
        +collectSuggestions(TrieNode startNode, String prefix) List~Suggestion~
    }

    class Suggestion {
        -String word
        -int weight
    }

    class RankingStrategy {
        <<interface>>
        +rank(List~Suggestion~ suggestions) List~Suggestion~
    }

    class FrequencyBasedRanking
    class AlphabeticalRanking
    class PersonalizedRanking {
        -Map~String, Integer~ userSearchCounts
    }
    class RecencyWeightedRanking {
        -Map~String, Instant~ lastSearchedTimes
        -Duration halfLife
        -Clock clock
    }

    class AutocompleteSystem {
        -Trie trie
        -RankingStrategy rankingStrategy
        -int maxSuggestions
        +addWord(String word) void
        +getSuggestions(String prefix) List~String~
    }

    class AutocompleteSystemBuilder {
        +withRankingStrategy(RankingStrategy) AutocompleteSystemBuilder
        +withMaxSuggestions(int) AutocompleteSystemBuilder
        +build() AutocompleteSystem
    }

    class ConcurrentTrie {
        -Trie trie
        -ReadWriteLock readWriteLock
        +insert(String word) void
        +suggestionsFor(String prefix) List~Suggestion~
    }

    class ConcurrentAutocompleteSystem {
        -ConcurrentTrie concurrentTrie
        -RankingStrategy rankingStrategy
        -int maxSuggestions
    }

    class FuzzySearch {
        -Trie trie
        +search(String query, int maxEdits) List~Suggestion~
    }

    class ShardedAutocomplete {
        -Map~Character, AutocompleteSystem~ shardsByFirstLetter
        -Map~String, List~String~~ topSuggestionsCache
        +addWord(String word) void
        +getSuggestions(String prefix) List~String~
    }

    Trie *-- TrieNode : root & edges
    Trie ..> Suggestion : collects
    RankingStrategy <|.. FrequencyBasedRanking
    RankingStrategy <|.. AlphabeticalRanking
    RankingStrategy <|.. PersonalizedRanking
    RankingStrategy <|.. RecencyWeightedRanking
    AutocompleteSystem *-- Trie
    AutocompleteSystem o-- RankingStrategy
    AutocompleteSystemBuilder ..> AutocompleteSystem : builds
    ConcurrentTrie *-- Trie : guards with RWLock
    ConcurrentAutocompleteSystem *-- ConcurrentTrie
    ConcurrentAutocompleteSystem o-- RankingStrategy
    FuzzySearch o-- Trie : Levenshtein DFS
    ShardedAutocomplete o-- AutocompleteSystem : shards by 1st char
```

### Core Requirements & Scope
- **In scope:**
  - Case-insensitive word indexing (`Locale.ROOT`) with cumulative frequency tracking in a `Trie`.
  - Pluggable `RankingStrategy` interface supporting **frequency-based**, **alphabetical**, **per-user personalized**, and **exponentially recency-decayed** ranking without modifying `Trie` or `AutocompleteSystem`.
  - Fluent `AutocompleteSystemBuilder` with safe defaults (frequency ranking, top 10).
  - Read-heavy concurrency via `ConcurrentTrie` (`ReentrantReadWriteLock`) and `ConcurrentAutocompleteSystem`.
  - Production-style interview extensions: incremental Levenshtein `FuzzySearch` with branch pruning, and `ShardedAutocomplete` with first-character partitioning and targeted prefix cache invalidation.
- **Assumptions & constraints:**
  - Words and sharded prefixes must be non-blank (`IllegalArgumentException` otherwise).
  - `TrieNode` uses `HashMap<Character, TrieNode>` rather than `TrieNode[26]`, supporting multi-word phrases (spaces), digits, and Unicode characters cleanly.

---

## Complexity Analysis

Let $L$ = word/prefix length, $M$ = nodes in the matched prefix subtree, $C$ = candidate words under that prefix, $K$ = `maxSuggestions`, and $N$ = total nodes in the trie.

| Operation | Time Complexity | Space Complexity | Notes |
|---|---|---|---|
| `Trie.insert(word)` | $O(L)$ | $O(L)$ worst-case | Creates missing nodes along the path and increments frequency |
| `Trie.searchPrefix(prefix)` | $O(L)$ | $O(1)$ | Direct character-by-character map walk |
| `AutocompleteSystem.getSuggestions(prefix)` | $O(L + M + C \log C)$ | $O(C)$ | Prefix walk + DFS collection + ranking sort + top-$K$ limit |
| `FuzzySearch.search(query, maxEdits)` | $O(N \cdot L)$ worst-case | $O(L^2)$ stack + DP rows | Prunes subtrees whose min Levenshtein row exceeds `maxEdits` |
| `ShardedAutocomplete.getSuggestions(prefix)` | $O(1)$ cache hit | $O(\text{cached prefixes} \cdot K)$ | Falls back to single-shard lookup on cache miss |

---

## Key Engineering Trade-offs & Interview Follow-ups

| Decision | Choice Made | Trade-off / Alternative Considered |
|---|---|---|
| **`HashMap` vs. `TrieNode[26]`** | `HashMap<Character, TrieNode>` | Supports spaces (`"world cup"`), punctuation, and Unicode with lower memory for sparse branches; slightly higher per-entry overhead than a 26-slot array for lowercase ASCII-only dictionaries. |
| **DFS on Query vs. Precomputed Top-K per Node** | Collect via DFS + rank at query time | Keeps writes fast ($O(L)$) and allows dynamic ranking strategies (e.g., per-user `PersonalizedRanking` or time-varying `RecencyWeightedRanking`) over one shared trie. Caching top-$K$ at every node gives $O(L)$ reads at the cost of higher memory and slower writes; `ShardedAutocomplete` demonstrates caching hot prefixes instead. |
| **`ReentrantReadWriteLock` vs. `synchronized`** | `ReentrantReadWriteLock` in `ConcurrentTrie` | Unlike LRU cache (where `get()` mutates state), autocomplete reads are pure traversals—so multiple readers safely run in parallel under a shared read lock. One read lock spans both `searchPrefix` and `collectSuggestions` to prevent torn reads, while ranking runs outside the lock. |
| **Incremental Levenshtein Pruning** | Per-level DP row in `FuzzySearch` | Computing edit distance row-by-row during trie DFS shares work across common prefixes and prunes entire branches once `min(row) > maxEdits`, avoiding a full $O(|D| \cdot L^2)$ scan. |
| **First-Letter Sharding & Cache Invalidation** | `ShardedAutocomplete` | Limits shard fan-out and invalidates only cached prefixes where `word.startsWith(cachedPrefix)` on writes. In real skewed corpora (e.g., `'s'` vs. `'x'`), production systems shard by 2-character prefix ranges or hash-partition hot prefixes. |
| **Injectable `Clock` for Recency Decay** | `RecencyWeightedRanking(..., Clock)` | Exponential half-life decay (`weight * 0.5^(elapsed / halfLife)`) naturally demotes stale spikes without manual periodic resets, and injecting `Clock` keeps scoring deterministic in unit tests. |

---

## Project Layout

```text
design-autocomplete-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/autocomplete/
    │   ├── AutocompleteSystem.java                    # Main facade (normalize -> trie -> rank -> top-K)
    │   ├── AutocompleteDemo.java                      # Core frequency & alphabetical ranking demo
    │   ├── core/
    │   │   ├── Trie.java                              # Prefix tree with O(L) insert/search & DFS collect
    │   │   ├── TrieNode.java                          # HashMap-backed trie node with frequency counter
    │   │   └── Suggestion.java                        # Immutable (word, weight) candidate
    │   ├── strategy/
    │   │   ├── RankingStrategy.java                   # Pluggable ranking strategy interface
    │   │   ├── FrequencyBasedRanking.java             # Highest frequency first, alphabetical tie-break
    │   │   └── AlphabeticalRanking.java               # Lexicographical (A-Z) ordering
    │   ├── builder/
    │   │   └── AutocompleteSystemBuilder.java         # Fluent builder with defaults & validation
    │   ├── concurrency/
    │   │   ├── ConcurrentTrie.java                    # ReentrantReadWriteLock-guarded trie
    │   │   ├── ConcurrentAutocompleteSystem.java      # Thread-safe autocomplete facade
    │   │   └── ConcurrencyDemo.java                   # 4 writers + 4 readers contention demo
    │   └── extensions/
    │       ├── fuzzy/
    │       │   ├── FuzzySearch.java                   # Levenshtein trie DFS with branch pruning
    │       │   └── FuzzySearchDemo.java
    │       ├── personalized/
    │       │   ├── PersonalizedRanking.java           # Per-user search boost over shared trie
    │       │   └── PersonalizedRankingDemo.java
    │       ├── recency/
    │       │   ├── RecencyWeightedRanking.java        # Exponential half-life time decay ranking
    │       │   └── RecencyWeightedRankingDemo.java
    │       └── sharding/
    │           ├── ShardedAutocomplete.java           # First-letter sharding + selective prefix cache
    │           └── ShardedAutocompleteDemo.java
    └── test/java/com/systemdesign/lld/autocomplete/
        └── AutocompleteSystemTest.java                # Unit + Virtual Threads concurrency test suite
```

---

## Quickstart

From this directory (`low-level-design/data-structure-and-search/design-autocomplete-system/`):

```bash
# Compile all sources and tests (Java 25, zero external dependencies)
javac -Xlint:all -Werror -d out $(find src -name '*.java')

# Run test suite
java -cp out com.systemdesign.lld.autocomplete.AutocompleteSystemTest

# Run core & extension demos
java -cp out com.systemdesign.lld.autocomplete.AutocompleteDemo
java -cp out com.systemdesign.lld.autocomplete.concurrency.ConcurrencyDemo
java -cp out com.systemdesign.lld.autocomplete.extensions.fuzzy.FuzzySearchDemo
java -cp out com.systemdesign.lld.autocomplete.extensions.personalized.PersonalizedRankingDemo
java -cp out com.systemdesign.lld.autocomplete.extensions.recency.RecencyWeightedRankingDemo
java -cp out com.systemdesign.lld.autocomplete.extensions.sharding.ShardedAutocompleteDemo
```

### Verified Output

```text
Running AutocompleteSystemTest...
  [PASS] trieInsertSearchAndFrequencies
  [PASS] frequencyAndAlphabeticalRanking
  [PASS] caseInsensitiveNormalizationAndBlankValidation
  [PASS] builderDefaultsAndValidation
  [PASS] concurrentTrieAndSystemStress
  [PASS] fuzzySearchEditBudgetsAndPruning
  [PASS] personalizedRankingBoostAndImmutability
  [PASS] recencyWeightedRankingWithFixedClock
  [PASS] shardedAutocompleteRoutingAndCacheInvalidation

Results: 9 passed, 0 failed
```

```text
=== Frequency-based ranking, top 5 ===
ca    -> [canada, car, candy, cart, cartoon]
CAR   -> [car, cart, cartoon]
xyz   -> []
=== Alphabetical ranking, top 3 ===
ca    -> [canada, candy, car]
do    -> [dog, door]
=== Adding words at runtime ===
ca    -> [cab, canada, candy]
```

```text
=== Inserts and queries on one shared trie ===
Expected count per word: 20000
car      20000
cart     20000
cartoon  20000
cat      20000
=== Thread-safe facade, top 3 ===
ca -> [car, cart, cartoon]
```

```text
=== Fuzzy search ===
Exact prefix 'recieve' found: false
recieve (max edits 1) -> [relieve]
recieve (max edits 2) -> [receive, recipe, relieve]
bananna (max edits 1) -> [banana]
```

```text
=== Personalized ranking on one shared trie ===
Everyone  ku -> [kung fu, kurta, kubernetes]
Developer ku -> [kubernetes, kung fu, kurta]
Shopper   ku -> [kurta, kung fu, kubernetes]
```

```text
=== Recency-weighted ranking, 30-day half-life ===
Frequency world -> [world cup, world map]
Recency   world -> [world map, world cup]
```

```text
=== Sharding with a top-K cache ===
Shards: 3
ca -> [car, cat]
do -> [dog, door]
Cached: ca=true, do=true
Adding 'canada' three times
Cached: ca=false, do=true
ca -> [canada, car, cat]
```

---

## References

- [Trie (Prefix Tree) — Wikipedia](https://en.wikipedia.org/wiki/Trie)
- [Fast and Easy Levenshtein Distance Using a Trie — Steve Hanov](https://stevehanov.ca/blog/?id=114) — Incremental DP row pruning technique used in `FuzzySearch`
- [Java `ReentrantReadWriteLock` (JDK 25 API)](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/locks/ReentrantReadWriteLock.html)
