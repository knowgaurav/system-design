# Design Autocomplete System

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Trie`, `Depth-first search`, `Strategy`, `Builder`

`AutocompleteSystem` lowercases each word and increments the frequency at its terminal trie node. For a prefix it collects all matching words, asks a `RankingStrategy` to sort them and takes the first `maxSuggestions` results.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster lesson](https://algomaster.io/learn/low-level-design/design-search-autocomplete)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Insert “car”, “cart” and “CART”. For “ca”, frequency ranking yields “cart” then “car”. Alphabetical ranking reverses them. The terminal node for “car” still has a child.

**Trace the demo** · [AutocompleteDemo](./src/main/java/com/systemdesign/lld/autocomplete/AutocompleteDemo.java)

For `ca`, the frequency example stops at five results. The alphabetical example returns eight. Both the ranking policy and the result limit matter when comparing these lists.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **How do repeats and ties work?** | A repeated word increments one counter. Frequency ranking compares weights in descending order, then words alphabetically. |
| **What if the prefix is missing or empty?** | A missing edge returns an empty result. An empty prefix starts collection at the root. |
| **Where is the result limit applied?** | After sorting. A limit of five still visits every matching node. The builder defaults to ten suggestions and frequency ranking. |
| **Why separate ranking from collection?** | The trie finds candidates independently of their order. Switching comparators leaves the index intact. |
| **Where does the search spend time?** | A short prefix can select most of the dictionary. The top-K cache follow-up trades faster reads for extra work when frequencies change. |

---

## Design Overview

The diagram summarizes the main Java types. Follow-up variants appear under [Extensions](#extensions).

```mermaid
classDiagram
    class AutocompleteSystemBuilder {
        -RankingStrategy rankingStrategy
        -int maxSuggestions
        +withRankingStrategy(RankingStrategy strategy) AutocompleteSystemBuilder
        +withMaxSuggestions(int max) AutocompleteSystemBuilder
        +build() AutocompleteSystem
    }
    class AutocompleteSystem {
        -Trie trie
        -RankingStrategy rankingStrategy
        -int maxSuggestions
        +addWord(String word) void
        +addWords(List~String~ words) void
        +getSuggestions(String prefix) List~String~
    }
    class Trie {
        -TrieNode root
        +insert(String word) void
        +searchPrefix(String prefix) TrieNode
        +collectSuggestions(TrieNode startNode, String prefix) List~Suggestion~
        -collect(TrieNode node, String currentPrefix, List~Suggestion~ suggestions) void
    }
    class TrieNode {
        -Map~Character, TrieNode~ children
        -boolean isEndOfWord
        -int frequency
        getChildren() Map~Character, TrieNode~
        isEndOfWord() boolean
        setEndOfWord(boolean endOfWord) void
        getFrequency() int
        incrementFrequency() void
    }
    class Suggestion {
        -String word
        -int weight
        +getWord() String
        +getWeight() int
    }
    class RankingStrategy {
        <<interface>>
        +rank(List~Suggestion~ suggestions) List~Suggestion~
    }
    class FrequencyBasedRanking {
        +rank(List~Suggestion~ suggestions) List~Suggestion~
    }
    class AlphabeticalRanking {
        +rank(List~Suggestion~ suggestions) List~Suggestion~
    }
    AutocompleteSystemBuilder ..> AutocompleteSystem : builds
    AutocompleteSystem *-- Trie : indexes words
    AutocompleteSystem o-- RankingStrategy : orders matches
    Trie *-- TrieNode : root
    TrieNode --> TrieNode : children
    Trie ..> Suggestion : collects
    RankingStrategy ..> Suggestion : sorts
    RankingStrategy <|.. FrequencyBasedRanking
    RankingStrategy <|.. AlphabeticalRanking
```

## Complexity Analysis

Let $P$ be the prefix length, $V$ the number of nodes below it and $M$ the number of matching words.

| Operation | Cost |
|---|---|
| Insert a word of length $L$ | Expected $O(L)$ time and at most $L$ new nodes. |
| Find and collect | Expected $O(P + V)$ node visits, plus the cost of copying strings when extending prefixes. Recursion depth follows the longest remaining suffix. |
| Rank and limit | $O(M \log M)$ comparisons and $O(M)$ list space. Lexicographic comparisons can scan a shared prefix. |

---

## Project Layout

```text
design-autocomplete-system/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/autocomplete/
    │   ├── builder/
    │   │   └── AutocompleteSystemBuilder.java  # Ranking policy and result limit
    │   ├── core/
    │   │   ├── Suggestion.java                 # Word and ranking weight
    │   │   ├── Trie.java                       # Prefix lookup and subtree traversal
    │   │   └── TrieNode.java                   # Child edges, word boundary and count
    │   ├── strategy/
    │   │   ├── AlphabeticalRanking.java        # Lexicographic word order
    │   │   ├── FrequencyBasedRanking.java      # Weight descending, word ascending
    │   │   └── RankingStrategy.java            # Order matching words
    │   ├── AutocompleteDemo.java               # Run the course scenarios
    │   └── AutocompleteSystem.java             # Normalize, collect, rank and limit
    └── test/java/com/systemdesign/lld/autocomplete/
        └── AutocompleteSystemTest.java         # Frequency ordering and missing prefix
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `builder` | [AutocompleteSystemBuilder.java](./src/main/java/com/systemdesign/lld/autocomplete/builder/AutocompleteSystemBuilder.java) |
| `core` | [Suggestion.java](./src/main/java/com/systemdesign/lld/autocomplete/core/Suggestion.java) · [Trie.java](./src/main/java/com/systemdesign/lld/autocomplete/core/Trie.java) · [TrieNode.java](./src/main/java/com/systemdesign/lld/autocomplete/core/TrieNode.java) |
| `strategy` | [AlphabeticalRanking.java](./src/main/java/com/systemdesign/lld/autocomplete/strategy/AlphabeticalRanking.java) · [FrequencyBasedRanking.java](./src/main/java/com/systemdesign/lld/autocomplete/strategy/FrequencyBasedRanking.java) · [RankingStrategy.java](./src/main/java/com/systemdesign/lld/autocomplete/strategy/RankingStrategy.java) |
| Main | [AutocompleteDemo.java](./src/main/java/com/systemdesign/lld/autocomplete/AutocompleteDemo.java) · [AutocompleteSystem.java](./src/main/java/com/systemdesign/lld/autocomplete/AutocompleteSystem.java) |
| Local test | [AutocompleteSystemTest.java](./src/test/java/com/systemdesign/lld/autocomplete/AutocompleteSystemTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-search-autocomplete#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-search-autocomplete#5-run-and-test)

Look for `toLowerCase()` on both paths. The example uses the default locale and assumes valid inputs.

From this folder, run the local check for **frequency ordering and missing prefix** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.autocomplete.AutocompleteSystemTest
java -cp "$classes" com.systemdesign.lld.autocomplete.AutocompleteDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Frequency ordering and missing prefix

----------- SCENARIO 1: Frequency-based Ranking -----------
Suggestions for 'ca': [canada, car, candy, canopy, captain]
Suggestions for 'car': [car, cart, cartoon]

----------- SCENARIO 2: Alphabetical Ranking -----------
Suggestions for 'ca' (alphabetical): [canada, candy, canopy, captain, car, cart, cartoon, cat]
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-search-autocomplete#6-concurrency-and-thread-safety)

The main trie has mutable child maps and counters. For concurrent updates, hold a read lock across prefix lookup and collection. Hold the write lock through node creation and the frequency increment.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class Trie {
    private final TrieNode root = new TrieNode();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public void insert(String word) {
        lock.writeLock().lock();
        try {
            TrieNode current = root;
            for (char ch : word.toCharArray()) {
                current = current.getChildren().computeIfAbsent(ch, c -> new TrieNode());
            }
            current.setEndOfWord(true);
            current.incrementFrequency();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<Suggestion> suggestionsFor(String prefix) {
        lock.readLock().lock();
        try {
            TrieNode node = searchPrefix(prefix);
            if (node == null) {
                return Collections.emptyList();
            }
            List<Suggestion> suggestions = new ArrayList<>();
            collect(node, prefix, suggestions);
            return suggestions;
        } finally {
            lock.readLock().unlock();
        }
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-search-autocomplete#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Fuzzy, Typo-Tolerant Matching</summary>

```java
public List<Suggestion> fuzzySearch(String query, int maxEdits) {
    List<Suggestion> results = new ArrayList<>();
    fuzzyCollect(root, "", query, maxEdits, results);
    return results;
}

private void fuzzyCollect(TrieNode node, String built, String remaining,
                          int budget, List<Suggestion> out) {
    if (budget < 0) return;
    if (remaining.isEmpty() && node.isEndOfWord()) {
        out.add(new Suggestion(built, node.getFrequency()));
    }
    for (var entry : node.getChildren().entrySet()) {
        char ch = entry.getKey();

        int cost = (!remaining.isEmpty() && remaining.charAt(0) == ch) ? 0 : 1;
        String rest = remaining.isEmpty() ? remaining : remaining.substring(1);
        fuzzyCollect(entry.getValue(), built + ch, cost == 0 ? rest : remaining, budget - cost, out);
    }
}
```

</details>

<details>
<summary>Personalized Suggestions</summary>

```java
class PersonalizedRanking implements RankingStrategy {
    private final Map<String, Integer> userHistory;

    public PersonalizedRanking(Map<String, Integer> userHistory) {
        this.userHistory = userHistory;
    }

    @Override
    public List<Suggestion> rank(List<Suggestion> suggestions) {
        return suggestions.stream()

            .sorted(Comparator.comparingInt(
                (Suggestion s) -> s.getWeight() + userHistory.getOrDefault(s.getWord(), 0))
                .reversed())
            .collect(Collectors.toList());
    }
}
```

</details>

<details>
<summary>Recency-Weighted Ranking</summary>

```java
class RecencyWeightedRanking implements RankingStrategy {
    private final Map<String, Long> lastSearched;
    private final double halfLifeSeconds;

    @Override
    public List<Suggestion> rank(List<Suggestion> suggestions) {
        long now = Instant.now().getEpochSecond();
        return suggestions.stream()
            .sorted(Comparator.comparingDouble(
                (Suggestion s) -> decayedScore(s, now)).reversed())
            .collect(Collectors.toList());
    }

    private double decayedScore(Suggestion s, long now) {
        long age = now - lastSearched.getOrDefault(s.getWord(), now);

        return s.getWeight() * Math.pow(0.5, age / halfLifeSeconds);
    }
}
```

</details>

<details>
<summary>Sharding and a Top-K Cache</summary>

```java
class ShardedAutocomplete {
    private final Map<Character, AutocompleteSystem> shards;
    private final Map<String, List<String>> topKCache = new ConcurrentHashMap<>();

    public List<String> getSuggestions(String prefix) {
        String key = prefix.toLowerCase();

        return topKCache.computeIfAbsent(key, k ->
            shards.get(k.charAt(0)).getSuggestions(k));
    }

    public void addWord(String word) {
        String w = word.toLowerCase();
        shards.get(w.charAt(0)).addWord(w);
        topKCache.keySet().removeIf(w::startsWith);
    }
}
```

</details>
