package com.systemdesign.concurrency.graphtraversal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.function.IntConsumer;

public final class GraphTraversal {
    private final Map<Integer, List<Integer>> graph;
    private final int workers;

    public GraphTraversal(Map<Integer, List<Integer>> edges, int workers) {
        if (workers < 1) throw new IllegalArgumentException();
        this.workers = workers;
        var copy = new HashMap<Integer, List<Integer>>();
        edges.forEach((key, neighbors) -> copy.put(key, List.copyOf(neighbors)));
        graph = Map.copyOf(copy);
    }

    public Map<Integer, Integer> bfs(int source, IntConsumer visit)
            throws InterruptedException, ExecutionException {
        var distance = new ConcurrentHashMap<Integer, Integer>();
        distance.put(source, 0);
        List<Integer> frontier = List.of(source);
        try (var pool = Executors.newFixedThreadPool(workers)) {
            while (!frontier.isEmpty()) {
                var next = new ConcurrentLinkedQueue<Integer>();
                var jobs = new ArrayList<Callable<Void>>();
                var level = frontier;
                for (int i = 0; i < Math.min(workers, level.size()); i++) {
                    int first = i;
                    jobs.add(() -> {
                        for (int j = first; j < level.size(); j += workers) {
                            int node = level.get(j);
                            visit.accept(node);
                            int depth = distance.get(node) + 1;
                            for (int child : graph.getOrDefault(node, List.of())) {
                                if (distance.putIfAbsent(child, depth) == null) next.add(child);
                            }
                        }
                        return null;
                    });
                }
                // Do not expand any depth d+1 vertex until all depth d work has finished.
                for (var result : pool.invokeAll(jobs)) result.get();
                frontier = List.copyOf(next);
            }
        }
        return Map.copyOf(distance);
    }

    public Set<Integer> dfs(int source, IntConsumer visit) {
        var seen = ConcurrentHashMap.<Integer>newKeySet();
        seen.add(source);
        try (var pool = new ForkJoinPool(workers)) {
            pool.invoke(new ExploreTask(graph, source, seen, visit, workers));
        }
        return Set.copyOf(seen);
    }
}
