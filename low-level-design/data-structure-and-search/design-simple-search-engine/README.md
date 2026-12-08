# Design Simple Search Engine

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Inverted index`, `Term frequency`, `Scoring`, `Ranking`

`SearchEngine` uses `DocumentStore` for document data and `InvertedIndex` for term lookup. `ScoringStrategy` assigns each match a number. `RankingStrategy` decides the order of the results.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-search-engine#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  Two documents match the same word twice. A title boost may change the scores. If the scores remain equal, an alphabetical tie-break makes paging predictable.

**Trace the demo** · [SearchEngineDemo](./src/main/java/com/systemdesign/lld/searchengine/SearchEngineDemo.java)

Search for `performance`. The title boost changes the score from 2 to 3. For `language`, both scores stay at 1 and the alphabetical tie-break determines their order.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why keep two strategies?** | A title boost changes the score of one document. A tie-break compares two scored results. Changing either rule should leave the other intact. |
| **What does phrase search require?** | A `Posting` with only document ID and frequency cannot prove adjacency. Check word positions or verify the phrase in the candidate document. |
| **How can a query race with indexing?** | A reader can see a posting before its document is ready. Publish both changes together and read a consistent set of candidates before ranking. |
| **Why might BM25 change the ranking?** | Raw counts reward repetition. BM25 reduces the benefit of repeated occurrences and accounts for document length. Rank the matching set before selecting a page. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class Document {
        -String id
        -String title
        -String content
        +toString() String
    }

    class Posting {
        -String documentId
        -int frequency
    }

    class SearchResult {
        -Document document
        -double score
        +toString() String
    }

    class DocumentStore {
        -Map~String, Document~ store
        +addDocument(Document doc) void
        +getDocument(String docId) Document
    }

    class InvertedIndex {
        -Map#60;String, List#60;Posting#62;#62; index
        +add(String term, String documentId, int frequency) void
        +getPostings(String term) List~Posting~
    }

    class ScoringStrategy {
        <<interface>>
        +calculateScore(String term, Posting posting, Document document) double
    }

    class TermFrequencyScoringStrategy {
        +calculateScore(String term, Posting posting, Document document) double
    }

    class TitleBoostScoringStrategy {
        -double TITLE_BOOST_FACTOR
        +calculateScore(String term, Posting posting, Document document) double
    }

    class RankingStrategy {
        <<interface>>
        +rank(List~SearchResult~ results) void
    }

    class ScoreBasedRankingStrategy {
        +rank(List~SearchResult~ results) void
    }

    class ScoreThenAlphabeticalRankingStrategy {
        +rank(List~SearchResult~ results) void
    }

    class SearchEngine {
        -SearchEngine instance
        -InvertedIndex invertedIndex
        -DocumentStore documentStore
        -ScoringStrategy scoringStrategy
        -RankingStrategy rankingStrategy
        -SearchEngine()
        +getInstance() SearchEngine
        +setScoringStrategy(ScoringStrategy scoringStrategy) void
        +setRankingStrategy(RankingStrategy rankingStrategy) void
        +indexDocuments(List~Document~ documents) void
        +indexDocument(Document doc) void
        +search(String query) List~SearchResult~
    }

    ScoringStrategy <|.. TermFrequencyScoringStrategy
    ScoringStrategy <|.. TitleBoostScoringStrategy
    RankingStrategy <|.. ScoreBasedRankingStrategy
    RankingStrategy <|.. ScoreThenAlphabeticalRankingStrategy
    SearchEngine *-- InvertedIndex
    SearchEngine *-- DocumentStore
    SearchEngine --> ScoringStrategy
    SearchEngine --> RankingStrategy
    InvertedIndex o--> Posting
    DocumentStore o--> Document
    SearchResult --> Document
    SearchEngine ..> SearchResult : creates
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Index a document | $O(T)$ | $O(U)$ | T tokens and U distinct terms, using a frequency map. |
| Read a term list | $O(P)$ | $O(1)$ | Iterate over P postings without copying them. |
| Sort matches | $O(M \log M)$ | $O(M)$ | M scored results with constant-time comparisons. |

---

## Project Layout

```text
design-simple-search-engine/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/searchengine/
    │   ├── entities/
    │   │   ├── Document.java                                  # id, title, content
    │   │   ├── InvertedIndex.java                             # add()
    │   │   ├── Posting.java                                   # documentId, frequency
    │   │   └── SearchResult.java                              # document, score
    │   ├── strategies/
    │   │   ├── ranking/
    │   │   │   ├── RankingStrategy.java                       # Order matching words
    │   │   │   ├── ScoreBasedRankingStrategy.java             # RankingStrategy · rank()
    │   │   │   └── ScoreThenAlphabeticalRankingStrategy.java  # RankingStrategy · rank()
    │   │   └── scoring/
    │   │       ├── ScoringStrategy.java                       # calculateScore()
    │   │       ├── TermFrequencyScoringStrategy.java          # ScoringStrategy · calculateScore()
    │   │       └── TitleBoostScoringStrategy.java             # ScoringStrategy · calculateScore()
    │   ├── DocumentStore.java                                 # addDocument()
    │   ├── SearchEngine.java                                  # indexDocuments(), indexDocument()
    │   └── SearchEngineDemo.java                              # Run the course scenarios
    └── test/java/com/systemdesign/lld/searchengine/
        └── SearchEngineTest.java                              # Independent posting lists
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [Document.java](./src/main/java/com/systemdesign/lld/searchengine/entities/Document.java) · [InvertedIndex.java](./src/main/java/com/systemdesign/lld/searchengine/entities/InvertedIndex.java) · [Posting.java](./src/main/java/com/systemdesign/lld/searchengine/entities/Posting.java) · [SearchResult.java](./src/main/java/com/systemdesign/lld/searchengine/entities/SearchResult.java) |
| `strategies/ranking` | [RankingStrategy.java](./src/main/java/com/systemdesign/lld/searchengine/strategies/ranking/RankingStrategy.java) · [ScoreBasedRankingStrategy.java](./src/main/java/com/systemdesign/lld/searchengine/strategies/ranking/ScoreBasedRankingStrategy.java) · [ScoreThenAlphabeticalRankingStrategy.java](./src/main/java/com/systemdesign/lld/searchengine/strategies/ranking/ScoreThenAlphabeticalRankingStrategy.java) |
| `strategies/scoring` | [ScoringStrategy.java](./src/main/java/com/systemdesign/lld/searchengine/strategies/scoring/ScoringStrategy.java) · [TermFrequencyScoringStrategy.java](./src/main/java/com/systemdesign/lld/searchengine/strategies/scoring/TermFrequencyScoringStrategy.java) · [TitleBoostScoringStrategy.java](./src/main/java/com/systemdesign/lld/searchengine/strategies/scoring/TitleBoostScoringStrategy.java) |
| Main | [DocumentStore.java](./src/main/java/com/systemdesign/lld/searchengine/DocumentStore.java) · [SearchEngine.java](./src/main/java/com/systemdesign/lld/searchengine/SearchEngine.java) · [SearchEngineDemo.java](./src/main/java/com/systemdesign/lld/searchengine/SearchEngineDemo.java) |
| Local test | [SearchEngineTest.java](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-search-engine#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-search-engine#5-run-and-test)

From this folder, run the local check for **independent posting lists** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.searchengine.SearchEngineTest
java -cp "$classes" com.systemdesign.lld.searchengine.SearchEngineDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Independent posting lists

Indexing documents...
Indexing complete.

====== TermFrequency Scoring + ScoreBased Ranking ======
--- Searching for: 'java' ---
Rank 1:  - Java Performance (Score: 3.00)
Rank 2:  - Python vs. Java (Score: 3.00)
Rank 3:  - Advanced Java Concepts (Score: 2.00)

--- Searching for: 'language' ---
Rank 1:  - Java Performance (Score: 1.00)
Rank 2:  - Introduction to Python (Score: 1.00)

--- Searching for: 'performance' ---
Rank 1:  - Java Performance (Score: 2.00)


====== TitleBoost Scoring + Score-then-Alphabetical Ranking ======
--- Searching for: 'java' ---
Rank 1:  - Java Performance (Score: 4.50)
Rank 2:  - Python vs. Java (Score: 4.50)
Rank 3:  - Advanced Java Concepts (Score: 3.00)

--- Searching for: 'language' ---
Rank 1:  - Introduction to Python (Score: 1.00)
Rank 2:  - Java Performance (Score: 1.00)

--- Searching for: 'performance' ---
Rank 1:  - Java Performance (Score: 3.00)

--- Searching for: 'paint' ---
  No results found.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-search-engine#6-concurrency-and-thread-safety)

The singleton accessor serializes initialization. An index update spans the document store and multiple posting lists. A reader could otherwise rank a document using only some of its terms.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class InvertedIndex {
    private final Map<String, List<Posting>> index = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public void add(String term, String documentId, int frequency) {
        lock.writeLock().lock();
        try {
            index.computeIfAbsent(term, k -> new ArrayList<>())
                 .add(new Posting(documentId, frequency));
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<Posting> getPostings(String term) {
        lock.readLock().lock();
        try {

            return new ArrayList<>(index.getOrDefault(term, Collections.emptyList()));
        } finally {
            lock.readLock().unlock();
        }
    }
}
```

```java
public void add(String term, String documentId, int frequency) {
    lock.writeLock().lock();
    try {

        index.computeIfAbsent(term, k -> new ArrayList<>())
             .add(new Posting(documentId, frequency));
    } finally {
        lock.writeLock().unlock();
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-search-engine#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>TF-IDF and BM25 Ranking</summary>

```java
class TfIdfScoringStrategy implements ScoringStrategy {
    private final int totalDocs;
    private final int docsContainingTerm;

    public double calculateScore(String term, Posting posting, Document doc) {
        double tf = posting.getFrequency();
        double idf = Math.log((double) totalDocs / (1 + docsContainingTerm));
        return tf * idf;
    }
}
```

</details>

<details>
<summary>Result Pagination</summary>

```java
public List<SearchResult> search(String query, int page, int pageSize) {
    List<SearchResult> ranked = search(query);
    int from = page * pageSize;
    if (from >= ranked.size()) return Collections.emptyList();
    int to = Math.min(from + pageSize, ranked.size());
    return ranked.subList(from, to);
}
```

</details>

<details>
<summary>Phrase and Boolean Queries</summary>

```java
public List<String> searchAnd(String term1, String term2) {
    Set<String> docs1 = toDocIds(invertedIndex.getPostings(term1));
    Set<String> docs2 = toDocIds(invertedIndex.getPostings(term2));
    docs1.retainAll(docs2);
    return new ArrayList<>(docs1);
}
```

</details>
