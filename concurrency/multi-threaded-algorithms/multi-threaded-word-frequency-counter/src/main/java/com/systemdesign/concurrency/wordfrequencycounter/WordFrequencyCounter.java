package com.systemdesign.concurrency.wordfrequencycounter;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.regex.Pattern;

public final class WordFrequencyCounter {
    static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

    public Map<String, Long> countWords(String text, int workers) {
        if (workers < 1) throw new IllegalArgumentException();
        var tokens = WORD.matcher(text.toLowerCase(Locale.ROOT)).results()
                .map(match -> match.group()).toList();
        if (tokens.isEmpty()) return Map.of();
        try (var pool = new ForkJoinPool(workers)) {
            int cutoff = Math.max(1, tokens.size() / pool.getParallelism());
            return Map.copyOf(pool.invoke(new CountTask(tokens, 0, tokens.size(), cutoff)));
        }
    }
}
