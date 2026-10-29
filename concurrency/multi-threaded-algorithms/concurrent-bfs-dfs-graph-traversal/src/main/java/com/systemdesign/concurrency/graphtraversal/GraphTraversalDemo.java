package com.systemdesign.concurrency.graphtraversal;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public final class GraphTraversalDemo {
    public static void main(String[] args) throws Exception {
        var traversal = new GraphTraversal(Map.of(1, List.of(2, 3), 2, List.of(4),
                3, List.of(4), 4, List.of(1)), 3);
        System.out.println("BFS distances = " + new TreeMap<>(traversal.bfs(1, v -> {})));
        System.out.println("DFS reachable = " + new TreeSet<>(traversal.dfs(1, v -> {})));
    }
}
