# Design Simple Search Engine

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Inverted index, term frequency

Index text under a document ID and retrieve ranked hits using any or all query terms.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class SearchEngineDemo {
        +main()
    }
    class SearchEngine {
        +page()
        +index()
        +remove()
        +search()
    }
    class ScoringStrategy
    class TitleBoostScoringStrategy {
        +score()
    }
    class TermFrequencyScoringStrategy {
        +score()
    }
    class InvertedIndex {
        +get()
        +getOrDefault()
        +remove()
        +put()
    }
    class DocumentStore {
        +put()
        +remove()
        +get()
        +size()
    }
    class ScoreThenAlphabeticalRankingStrategy {
        +compare()
    }
    SearchEngineDemo ..> SearchEngine
    SearchEngineDemo ..> ScoringStrategy
    SearchEngineDemo ..> TitleBoostScoringStrategy
    SearchEngineDemo ..> TermFrequencyScoringStrategy
    SearchEngine ..> ScoringStrategy
    SearchEngine ..> InvertedIndex
    SearchEngine ..> DocumentStore
    SearchEngine ..> ScoreThenAlphabeticalRankingStrategy
    TitleBoostScoringStrategy ..|> ScoringStrategy
    TermFrequencyScoringStrategy ..|> ScoringStrategy
```

### Rules and scope

Case folding uses Locale.ROOT. Duplicate query tokens count once. Indexing an existing ID removes its old postings before inserting the replacement.

## Complexity and Trade-offs

A reverse map speeds deletion at the cost of an extra set per document. For P visited postings and M matches, ranking costs O(P + M log M) after tokenization. The limit applies after sorting.

## Extensions

Positional index, TF-IDF, BM25, title boosting, Boolean and phrase queries, paging.

Positions cost O(T) space for T tokens. Ranked queries score each match and sort the full result set before slicing. AND binds more tightly than OR. Quotes require consecutive words within one field.

## Concurrency and Thread Safety

A write lock protects replacement of both document metadata and postings. Queries build a consistent snapshot under a shared lock. Sorting and custom scoring run after release.

## Test Coverage

- **Behavior**  [`rankingAndIntersection`](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java), [`replaceAndRemove`](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java), [`stableTies`](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java), [`phrasesAndBooleanPrecedence`](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java), [`rankingAndPagination`](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java)
- **Concurrency**  [`parallelIndexing`](./src/main/java/com/systemdesign/lld/searchengine/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`DocumentStore.java`](./src/main/java/com/systemdesign/lld/searchengine/DocumentStore.java)
- [`SearchEngine.java`](./src/main/java/com/systemdesign/lld/searchengine/SearchEngine.java)
- [`SearchEngineDemo.java`](./src/main/java/com/systemdesign/lld/searchengine/SearchEngineDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/searchengine/concurrency/ConcurrencyDemo.java)

**entities**

- [`Document.java`](./src/main/java/com/systemdesign/lld/searchengine/entities/Document.java)
- [`InvertedIndex.java`](./src/main/java/com/systemdesign/lld/searchengine/entities/InvertedIndex.java)
- [`Posting.java`](./src/main/java/com/systemdesign/lld/searchengine/entities/Posting.java)
- [`SearchResult.java`](./src/main/java/com/systemdesign/lld/searchengine/entities/SearchResult.java)

**extensions**

- [`Hit.java`](./src/main/java/com/systemdesign/lld/searchengine/extensions/Hit.java)
- [`Relevance.java`](./src/main/java/com/systemdesign/lld/searchengine/extensions/Relevance.java)

**strategies/ranking**

- [`RankingStrategy.java`](./src/main/java/com/systemdesign/lld/searchengine/strategies/ranking/RankingStrategy.java)
- [`ScoreBasedRankingStrategy.java`](./src/main/java/com/systemdesign/lld/searchengine/strategies/ranking/ScoreBasedRankingStrategy.java)
- [`ScoreThenAlphabeticalRankingStrategy.java`](./src/main/java/com/systemdesign/lld/searchengine/strategies/ranking/ScoreThenAlphabeticalRankingStrategy.java)

**strategies/scoring**

- [`ScoringStrategy.java`](./src/main/java/com/systemdesign/lld/searchengine/strategies/scoring/ScoringStrategy.java)
- [`TermFrequencyScoringStrategy.java`](./src/main/java/com/systemdesign/lld/searchengine/strategies/scoring/TermFrequencyScoringStrategy.java)
- [`TitleBoostScoringStrategy.java`](./src/main/java/com/systemdesign/lld/searchengine/strategies/scoring/TitleBoostScoringStrategy.java)

**tests**

- [`SearchEngineTest.java`](./src/test/java/com/systemdesign/lld/searchengine/SearchEngineTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.searchengine.SearchEngineTest
java -cp out com.systemdesign.lld.searchengine.SearchEngineDemo
java -cp out com.systemdesign.lld.searchengine.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] rankingAndIntersection
  [PASS] replaceAndRemove
  [PASS] stableTies
  [PASS] phrasesAndBooleanPrecedence
  [PASS] rankingAndPagination
  [PASS] parallelIndexing
Results: 6 passed, 0 failed
[SearchResult[id=b, title=Tea, score=0.7261541891580381], SearchResult[id=a, title=Cold brew, score=0.3487890651710437]]
[SearchResult[id=a, title=Cold brew, score=4.0]]
[SearchResult[id=a, title=Cold brew, score=2.0], SearchResult[id=b, title=Tea, score=1.0]]
Verified parallelIndexing
```
