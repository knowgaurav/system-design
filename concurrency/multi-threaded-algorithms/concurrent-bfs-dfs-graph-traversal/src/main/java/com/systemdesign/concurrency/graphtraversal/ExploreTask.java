package com.systemdesign.concurrency.graphtraversal;

import java.io.Serial;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.RecursiveAction;
import java.util.function.IntConsumer;

// The visitor and graph belong to this local traversal only.
@SuppressWarnings("serial")
final class ExploreTask extends RecursiveAction {
    @Serial
    private static final long serialVersionUID = 1L;
    private final Map<Integer, List<Integer>> graph;
    private final int source;
    private final Set<Integer> seen;
    private final IntConsumer visitor;
    private int budget;

    ExploreTask(Map<Integer, List<Integer>> graph, int source, Set<Integer> seen,
                IntConsumer visitor, int budget) {
        this.graph = graph;
        this.source = source;
        this.seen = seen;
        this.visitor = visitor;
        this.budget = budget;
    }

    @Override
    protected void compute() {
        var stack = new ArrayDeque<Integer>();
        var branches = new ArrayList<ExploreTask>();
        stack.push(source);
        while (!stack.isEmpty()) {
            int node = stack.pop();
            visitor.accept(node);
            for (int child : graph.getOrDefault(node, List.of())) {
                if (!seen.add(child)) continue;
                if (budget > 1 && !stack.isEmpty()) {
                    int share = budget / 2;
                    budget -= share;
                    var branch = new ExploreTask(graph, child, seen, visitor, share);
                    branches.add(branch);
                    branch.fork();
                } else {
                    stack.push(child);
                }
            }
        }
        for (var branch : branches.reversed()) branch.join();
    }
}
