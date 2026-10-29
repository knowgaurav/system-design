package com.systemdesign.concurrency.graphtraversal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public final class GraphTraversalTest {

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Invariant failed");
    }

    public static void main(String[] args) throws Exception {
        diamondCycleAndShortcut();
        deepChainAndIsolatedSource();
        sameLevelParallelism();
        System.out.println("Passed 3 checks for GraphTraversal");
    }

    private static void diamondCycleAndShortcut() throws Exception {
        var graph = new GraphTraversal(Map.of(0, List.of(1, 2, 1), 1, List.of(3),
                2, List.of(4), 3, List.of(4), 4, List.of(0), 9, List.of(9)), 3);
        var visited = ConcurrentHashMap.<Integer>newKeySet();
        var distance = graph.bfs(0, v -> check(visited.add(v)));
        check(distance.equals(Map.of(0, 0, 1, 1, 2, 1, 3, 2, 4, 2)));
        check(visited.equals(distance.keySet()));
        visited.clear();
        check(graph.dfs(0, v -> check(visited.add(v))).equals(distance.keySet()));
        check(visited.equals(distance.keySet()));
    }

    private static void deepChainAndIsolatedSource() throws Exception {
        var chain = new HashMap<Integer, List<Integer>>();
        for (int i = 0; i < 10000; i++) chain.put(i, List.of(i + 1));
        var graph = new GraphTraversal(chain, 2);
        check(graph.dfs(0, v -> {}).size() == 10001);
        check(graph.bfs(-1, v -> {}).equals(Map.of(-1, 0)));
    }

    private static void sameLevelParallelism() throws Exception {
        var graph = new GraphTraversal(Map.of(0, List.of(1, 2)), 2);
        var together = new CountDownLatch(2);
        IntConsumer visitor = v -> {
            if (v == 0) return;
            together.countDown();
            try {
                check(together.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        };
        check(graph.bfs(0, visitor).size() == 3);
    }
}
