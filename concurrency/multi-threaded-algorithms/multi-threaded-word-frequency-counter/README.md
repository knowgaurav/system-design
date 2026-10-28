# Multi-threaded Word Frequency Counter

> **Track** Concurrency · **Stack** Java 25 · **Key concepts** MapReduce · Token boundaries

Count contiguous runs of Unicode letters and numbers after locale-neutral lowercasing. Punctuation and combining marks separate runs.

← [Back to Concurrency](../../README.md)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

## Interview Revision

**Walkthrough**  The phrase Code once, review twice. Code twice! produces two code tokens and two twice tokens. Sorting keys only affects display.

**Trace the demo** · [WordFrequencyCounterDemo](./src/main/java/com/systemdesign/concurrency/wordfrequencycounter/WordFrequencyCounterDemo.java) · [Verified output](#verified-output)

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **What happens to a long word crossing a nominal split?** | All splits use token indices. Even a very long token belongs to exactly one leaf. |
| **Why avoid a shared counter per word?** | A frequent word would concentrate updates on one location. Private counts move contention to the merge phase. |

## Design Overview

```mermaid
flowchart TD
    N0["Normalize and tokenize"] --> N1["Split token ranges"] --> N2["Count locally"] --> N3["Join and add counts"]
    N0 -->|No tokens| E["Return empty map"]
```

## Complexity Analysis

Expected O(c + t log p) work for c characters, t tokens and p leaf partitions, with O(c + t) storage. Sequential parsing limits speedup.

## Project Layout

Main and test sources share the package `com.systemdesign.concurrency.wordfrequencycounter`. Open the file links to follow the implementation.

| Root | Source | Responsibility |
|---|---|---|
| main | [CountTask.java](./src/main/java/com/systemdesign/concurrency/wordfrequencycounter/CountTask.java) | Reduce independent word counts |
| main | [WordFrequencyCounter.java](./src/main/java/com/systemdesign/concurrency/wordfrequencycounter/WordFrequencyCounter.java) | Normalize input and submit the root counting task |
| main | [WordFrequencyCounterDemo.java](./src/main/java/com/systemdesign/concurrency/wordfrequencycounter/WordFrequencyCounterDemo.java) | Run the Multi-threaded Word Frequency Counter example |
| test | [WordFrequencyCounterTest.java](./src/test/java/com/systemdesign/concurrency/wordfrequencycounter/WordFrequencyCounterTest.java) | Exercise the cases listed under Test Coverage |

## Quickstart

Run from this problem directory with JDK 25. Compilation uses a temporary output directory.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -Xlint:all -Werror -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.concurrency.wordfrequencycounter.WordFrequencyCounterTest
java -cp "$classes" com.systemdesign.concurrency.wordfrequencycounter.WordFrequencyCounterDemo
```

### Verified Output

```text
Passed 2 checks for WordFrequencyCounter
{code=2, once=1, review=1, twice=2}
```

## Concurrency and Thread Safety

Tokenize before partitioning. Each leaf builds a private map. A parent owns both maps after joining and adds the smaller one into the larger.

<details>
<summary>Review the implementation of CountTask.compute</summary>

```java
protected Map<String, Long> compute() {
    if (end - start <= cutoff) {
        var counts = new HashMap<String, Long>();
        for (int i = start; i < end; i++) counts.merge(tokens.get(i), 1L, Long::sum);
        return counts;
    }
    int mid = start + (end - start) / 2;
    var left = new CountTask(tokens, start, mid, cutoff);
    left.fork();
    var right = new CountTask(tokens, mid, end, cutoff).compute();
    var other = left.join();
    if (right.size() < other.size()) return merge(other, right);
    return merge(right, other);
}
```

</details>

## Extensions

Tokenization here is sequential and materializes all tokens. For large files, assign each token to the chunk containing its first character and scan through the end of that token.

## Test Coverage

- [x] `caseAndBoundaries()` — Preserve accented letters and a 50,000-character token while splitting punctuation.
- [x] `matchesSequentialCounts()` — One through four workers produce the same known frequency map for 7,200 tokens.
