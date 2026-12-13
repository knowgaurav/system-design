package com.systemdesign.lld.stackoverflow;

import com.systemdesign.lld.stackoverflow.strategy.KeywordSearchStrategy;

import java.util.Set;

public final class StackOverflowDemo {
    public static void main(String[] args) throws Exception {
        var forum = new StackOverflowService();
        long q = forum.ask("Ada", "Stream reduction", Set.of("java"));
        long a = forum.answer(q, "Max", "Use reduce");
        forum.vote(q, a, "Ada", 1);
        forum.accept(q, a, "Ada");
        System.out.println("Contributor score = " + forum.points("Max"));
        System.out.println(forum.search(new KeywordSearchStrategy(), "REDUCTION"));
    }
}
