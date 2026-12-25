package com.systemdesign.lld.autocomplete;

import com.systemdesign.lld.autocomplete.builder.AutocompleteSystemBuilder;
import com.systemdesign.lld.autocomplete.concurrency.ConcurrentAutocompleteSystem;
import com.systemdesign.lld.autocomplete.concurrency.ConcurrentTrie;
import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.core.TrieNode;
import com.systemdesign.lld.autocomplete.extensions.fuzzy.FuzzySearch;
import com.systemdesign.lld.autocomplete.extensions.personalized.PersonalizedRanking;
import com.systemdesign.lld.autocomplete.extensions.recency.RecencyWeightedRanking;
import com.systemdesign.lld.autocomplete.extensions.sharding.ShardedAutocomplete;
import com.systemdesign.lld.autocomplete.strategy.AlphabeticalRanking;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Self-contained verification suite for {@link AutocompleteSystem}, {@link Trie},
 * {@link ConcurrentTrie}, and all ranking/search/sharding extensions.
 */
public final class AutocompleteSystemTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("Running AutocompleteSystemTest...");

        run("trieInsertSearchAndFrequencies", AutocompleteSystemTest::testTrieInsertSearchAndFrequencies);
        run("frequencyAndAlphabeticalRanking", AutocompleteSystemTest::testFrequencyAndAlphabeticalRanking);
        run("caseInsensitiveNormalizationAndBlankValidation", AutocompleteSystemTest::testNormalizationAndValidation);
        run("builderDefaultsAndValidation", AutocompleteSystemTest::testBuilderDefaultsAndValidation);
        run("concurrentTrieAndSystemStress", AutocompleteSystemTest::testConcurrentTrieAndSystemStress);
        run("fuzzySearchEditBudgetsAndPruning", AutocompleteSystemTest::testFuzzySearch);
        run("personalizedRankingBoostAndImmutability", AutocompleteSystemTest::testPersonalizedRanking);
        run("recencyWeightedRankingWithFixedClock", AutocompleteSystemTest::testRecencyWeightedRanking);
        run("shardedAutocompleteRoutingAndCacheInvalidation", AutocompleteSystemTest::testShardedAutocomplete);

        System.out.printf("%nResults: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testTrieInsertSearchAndFrequencies() {
        Trie trie = new Trie();
        assertEquals(null, trie.searchPrefix("ca"), "missing prefix returns null");
        assertTrue(trie.searchPrefix("") != null, "empty prefix returns root");

        trie.insert("car");
        trie.insert("car");
        trie.insert("cart");
        trie.insert("dog");

        TrieNode caNode = trie.searchPrefix("ca");
        assertTrue(caNode != null, "prefix 'ca' should exist");

        List<Suggestion> matches = new AlphabeticalRanking().rank(trie.collectSuggestions(caNode, "ca"));
        assertEquals(2, matches.size(), "matches under 'ca'");
        assertEquals("car", matches.get(0).getWord(), "first match");
        assertEquals(2, matches.get(0).getWeight(), "car frequency");
        assertEquals("cart", matches.get(1).getWord(), "second match");
        assertEquals(1, matches.get(1).getWeight(), "cart frequency");
    }

    private static void testFrequencyAndAlphabeticalRanking() {
        List<String> history = List.of(
                "canada", "canada", "canada",
                "car", "car",
                "candy", "candy",
                "cat", "cart");

        AutocompleteSystem byFreq = new AutocompleteSystemBuilder()
                .withRankingStrategy(new FrequencyBasedRanking())
                .withMaxSuggestions(3)
                .build();
        byFreq.addWords(history);

        // candy and car tie at weight 2 -> alphabetical tie-break puts candy before car.
        assertEquals(List.of("canada", "candy", "car"), byFreq.getSuggestions("ca"), "frequency + tie-break");
        assertEquals(List.of(), byFreq.getSuggestions("xyz"), "unknown prefix returns empty");

        AutocompleteSystem byAlpha = new AutocompleteSystemBuilder()
                .withRankingStrategy(new AlphabeticalRanking())
                .withMaxSuggestions(2)
                .build();
        byAlpha.addWords(history);
        assertEquals(List.of("canada", "candy"), byAlpha.getSuggestions("ca"), "alphabetical top 2");
    }

    private static void testNormalizationAndValidation() {
        AutocompleteSystem system = new AutocompleteSystemBuilder().build();
        system.addWords(List.of("Canada", "CANADA", "canada", "Car"));

        assertEquals(List.of("canada", "car"), system.getSuggestions("CA"), "case-insensitive lookup");
        assertEquals(List.of("car"), system.getSuggestions("CAR"), "uppercase prefix matches");
        assertThrows(IllegalArgumentException.class, () -> system.addWord(""), "empty word rejected");
        assertThrows(IllegalArgumentException.class, () -> system.addWord("   "), "blank word rejected");
    }

    private static void testBuilderDefaultsAndValidation() {
        AutocompleteSystem defaultSystem = new AutocompleteSystemBuilder().build();
        for (int i = 0; i < 15; i++) {
            defaultSystem.addWord("item" + String.format("%02d", i));
        }
        assertEquals(10, defaultSystem.getSuggestions("item").size(), "default maxSuggestions is 10");

        assertThrows(NullPointerException.class,
                () -> new AutocompleteSystemBuilder().withRankingStrategy(null),
                "null strategy rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new AutocompleteSystemBuilder().withMaxSuggestions(0),
                "zero maxSuggestions rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new AutocompleteSystemBuilder().withMaxSuggestions(-3),
                "negative maxSuggestions rejected");
    }

    private static void testConcurrentTrieAndSystemStress() {
        final int writers = 4;
        final int readers = 4;
        final int rounds = 2_500;
        final List<String> words = List.of("car", "cart", "cartoon", "cat");

        ConcurrentTrie trie = new ConcurrentTrie();
        ConcurrentAutocompleteSystem system = new ConcurrentAutocompleteSystem(new FrequencyBasedRanking(), 3);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int w = 0; w < writers; w++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        for (int r = 0; r < rounds; r++) {
                            for (String word : words) {
                                trie.insert(word);
                                system.addWord(word);
                            }
                        }
                    } catch (Throwable ex) {
                        error.compareAndSet(null, ex);
                    }
                });
            }
            for (int r = 0; r < readers; r++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        for (int i = 0; i < rounds; i++) {
                            trie.suggestionsFor("ca");
                            List<String> top = system.getSuggestions("ca");
                            if (top.size() > 3) {
                                throw new AssertionError("Exceeded maxSuggestions: " + top.size());
                            }
                        }
                    } catch (Throwable ex) {
                        error.compareAndSet(null, ex);
                    }
                });
            }
            start.countDown();
        }

        if (error.get() != null) {
            throw new AssertionError("Concurrency test failed", error.get());
        }

        int expectedCount = writers * rounds;
        List<Suggestion> results = new AlphabeticalRanking().rank(trie.suggestionsFor("ca"));
        assertEquals(words.size(), results.size(), "all words indexed");
        for (Suggestion s : results) {
            assertEquals(expectedCount, s.getWeight(), "exact count for " + s.getWord());
        }
        assertEquals(List.of("car", "cart", "cartoon"), system.getSuggestions("ca"), "top 3 facade results");
    }

    private static void testFuzzySearch() {
        Trie trie = new Trie();
        List.of("receive", "receive", "receiver", "recipe", "relieve", "banana").forEach(trie::insert);
        FuzzySearch fuzzy = new FuzzySearch(trie);

        assertEquals(List.of("receive"), rankedWords(fuzzy.search("RECEIVE", 0)), "maxEdits=0 exact match");
        assertEquals(List.of("relieve"), rankedWords(fuzzy.search("recieve", 1)), "maxEdits=1 match");
        assertEquals(List.of("receive", "recipe", "relieve"), rankedWords(fuzzy.search("recieve", 2)), "maxEdits=2");
        assertEquals(List.of("banana"), rankedWords(fuzzy.search("bananna", 1)), "typo deletion match");
        assertEquals(List.of(), rankedWords(fuzzy.search("zzzzzz", 1)), "out of budget returns empty");
    }

    private static void testPersonalizedRanking() {
        Trie sharedTrie = new Trie();
        List.of("kubernetes", "kung fu", "kung fu", "kung fu", "kurta", "kurta").forEach(sharedTrie::insert);
        List<Suggestion> matches = sharedTrie.collectSuggestions(sharedTrie.searchPrefix("ku"), "ku");

        Map<String, Integer> mutableBoosts = new HashMap<>(Map.of("kubernetes", 10));
        PersonalizedRanking developerRanking = new PersonalizedRanking(mutableBoosts);
        mutableBoosts.clear(); // verify defensive copy

        assertEquals(List.of("kung fu", "kurta", "kubernetes"),
                wordsOf(new FrequencyBasedRanking().rank(matches)), "global baseline");
        assertEquals(List.of("kubernetes", "kung fu", "kurta"),
                wordsOf(developerRanking.rank(matches)), "developer personalized boost");
    }

    private static void testRecencyWeightedRanking() {
        Instant now = Instant.parse("2026-06-01T00:00:00Z");
        Clock fixedClock = Clock.fixed(now, ZoneOffset.UTC);
        Map<String, Instant> timestamps = Map.of(
                "world cup", now.minus(Duration.ofDays(365)),
                "world map", now.minus(Duration.ofDays(1)));

        AutocompleteSystem system = new AutocompleteSystemBuilder()
                .withRankingStrategy(new RecencyWeightedRanking(timestamps, Duration.ofDays(30), fixedClock))
                .build();
        system.addWords(Collections.nCopies(100, "world cup"));
        system.addWords(Collections.nCopies(10, "world map"));

        assertEquals(List.of("world map", "world cup"), system.getSuggestions("world"), "recent term outranks stale");

        assertThrows(IllegalArgumentException.class,
                () -> new RecencyWeightedRanking(timestamps, Duration.ZERO, fixedClock),
                "zero halfLife rejected");
        assertThrows(IllegalArgumentException.class,
                () -> new RecencyWeightedRanking(timestamps, Duration.ofSeconds(-1), fixedClock),
                "negative halfLife rejected");
    }

    private static void testShardedAutocomplete() {
        ShardedAutocomplete sharded = new ShardedAutocomplete(
                () -> new AutocompleteSystemBuilder().withMaxSuggestions(3).build());
        List.of("car", "car", "cat", "dog", "door", "apple").forEach(sharded::addWord);

        assertEquals(3, sharded.getShardCount(), "3 first-letter shards (a, c, d)");
        assertEquals(List.of("car", "cat"), sharded.getSuggestions("ca"), "shard 'c' query");
        assertEquals(List.of("dog", "door"), sharded.getSuggestions("do"), "shard 'd' query");
        assertEquals(List.of(), sharded.getSuggestions("zz"), "missing shard returns empty");
        assertTrue(sharded.isCached("ca") && sharded.isCached("do"), "both prefixes cached");

        // Adding 'canada' must invalidate 'ca' but leave unrelated 'do' cached.
        List.of("canada", "canada", "canada").forEach(sharded::addWord);
        assertTrue(!sharded.isCached("ca"), "'ca' cache invalidated");
        assertTrue(sharded.isCached("do"), "'do' cache preserved");
        assertEquals(List.of("canada", "car", "cat"), sharded.getSuggestions("ca"), "refreshed 'ca' results");

        assertThrows(IllegalArgumentException.class, () -> sharded.addWord("  "), "blank word rejected");
        assertThrows(IllegalArgumentException.class, () -> sharded.getSuggestions(""), "blank prefix rejected");
    }

    private static List<String> wordsOf(List<Suggestion> suggestions) {
        return suggestions.stream()
                .map(Suggestion::getWord)
                .toList();
    }

    private static List<String> rankedWords(List<Suggestion> suggestions) {
        return wordsOf(new FrequencyBasedRanking().rank(suggestions));
    }

    // --- Minimal test harness helpers ---

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("  [FAIL] " + name + ": " + t.getMessage());
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertThrows(Class<? extends Throwable> type, Runnable action, String msg) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError(msg + " (expected " + type.getSimpleName()
                    + ", got " + t.getClass().getSimpleName() + ")");
        }
        throw new AssertionError(msg + " (expected " + type.getSimpleName() + ")");
    }
}
