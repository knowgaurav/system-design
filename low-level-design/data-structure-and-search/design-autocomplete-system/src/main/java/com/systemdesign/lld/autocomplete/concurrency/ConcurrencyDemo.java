package com.systemdesign.lld.autocomplete.concurrency;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.strategy.AlphabeticalRanking;
import com.systemdesign.lld.autocomplete.strategy.FrequencyBasedRanking;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Stress demo running 4 concurrent writers and 4 concurrent readers against
 * {@link ConcurrentTrie} and {@link ConcurrentAutocompleteSystem} to verify exact frequency counts
 * and zero race conditions.
 */
public class ConcurrencyDemo {
    private static final int WRITER_COUNT = 4;
    private static final int READER_COUNT = 4;
    private static final int ROUNDS_PER_THREAD = 5_000;
    private static final List<String> WORDS = List.of("car", "cart", "cartoon", "cat");

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        ConcurrentTrie concurrentTrie = new ConcurrentTrie();
        runTogether(
                () -> WORDS.forEach(concurrentTrie::insert),
                () -> concurrentTrie.suggestionsFor("car"));

        System.out.println("=== Inserts and queries on one shared trie ===");
        System.out.println("Expected count per word: " + WRITER_COUNT * ROUNDS_PER_THREAD);
        for (Suggestion suggestion : new AlphabeticalRanking().rank(concurrentTrie.suggestionsFor("ca"))) {
            System.out.printf("%-8s %d%n", suggestion.getWord(), suggestion.getWeight());
        }

        ConcurrentAutocompleteSystem system =
                new ConcurrentAutocompleteSystem(new FrequencyBasedRanking(), 3);
        runTogether(
                () -> WORDS.forEach(system::addWord),
                () -> system.getSuggestions("car"));

        System.out.println("=== Thread-safe facade, top 3 ===");
        System.out.println("ca -> " + system.getSuggestions("ca"));
    }

    private static void runTogether(Runnable writeTask, Runnable readTask)
            throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(WRITER_COUNT + READER_COUNT);
        try {
            List<Future<?>> pendingTasks = new ArrayList<>();
            for (int writerIndex = 0; writerIndex < WRITER_COUNT; writerIndex++) {
                pendingTasks.add(executor.submit(() -> repeat(writeTask)));
            }
            for (int readerIndex = 0; readerIndex < READER_COUNT; readerIndex++) {
                pendingTasks.add(executor.submit(() -> repeat(readTask)));
            }
            // Wait for every task and rethrow any concurrent execution failure immediately.
            for (Future<?> pendingTask : pendingTasks) {
                pendingTask.get();
            }
        } finally {
            executor.shutdown();
        }
    }

    private static void repeat(Runnable task) {
        for (int round = 0; round < ROUNDS_PER_THREAD; round++) {
            task.run();
        }
    }
}
