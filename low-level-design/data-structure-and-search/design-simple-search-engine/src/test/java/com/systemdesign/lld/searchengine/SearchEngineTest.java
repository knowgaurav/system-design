package com.systemdesign.lld.searchengine;

public class SearchEngineTest {
    public static void main(String[] args) throws Exception {
        if (!SearchEngineTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var index = new InvertedIndex();
        index.add("tree", "a", 2);
        index.add("tree", "b", 1);
        assert index.getPostings("tree").size() == 2;
        assert index.getPostings("missing").isEmpty();
        System.out.println("Passed — Independent posting lists");
    }
}
