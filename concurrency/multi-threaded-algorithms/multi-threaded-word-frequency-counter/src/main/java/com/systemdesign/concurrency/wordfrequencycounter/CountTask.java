package com.systemdesign.concurrency.wordfrequencycounter;

import java.io.Serial;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.RecursiveTask;

// Local fork/join tasks are never serialized.
@SuppressWarnings("serial")
final class CountTask extends RecursiveTask<Map<String, Long>> {
    @Serial
    private static final long serialVersionUID = 1L;
    private final List<String> tokens;
    private final int start;
    private final int end;
    private final int cutoff;

    CountTask(List<String> tokens, int start, int end, int cutoff) {
        this.tokens = tokens;
        this.start = start;
        this.end = end;
        this.cutoff = cutoff;
    }

    @Override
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

    private Map<String, Long> merge(Map<String, Long> target, Map<String, Long> source) {
        source.forEach((word, count) -> target.merge(word, count, Long::sum));
        return target;
    }
}
