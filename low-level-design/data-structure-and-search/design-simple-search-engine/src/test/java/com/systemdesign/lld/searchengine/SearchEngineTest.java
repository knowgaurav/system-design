package com.systemdesign.lld.searchengine;

import com.systemdesign.lld.searchengine.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.searchengine.extensions.Hit;
import com.systemdesign.lld.searchengine.strategies.scoring.ScoringStrategy;

import java.util.List;

public final class SearchEngineTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("rankingAndIntersection", SearchEngineTest::rankingAndIntersection);
        run("replaceAndRemove", SearchEngineTest::replaceAndRemove);
        run("stableTies", SearchEngineTest::stableTies);
        run("phrasesAndBooleanPrecedence", SearchEngineTest::phrasesAndBooleanPrecedence);
        run("rankingAndPagination", SearchEngineTest::rankingAndPagination);
        run("parallelIndexing", ConcurrencyDemo::parallelIndexing);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void rankingAndIntersection() {
        var engine = new SearchEngine();
        engine.index("a", "Red, BLUE.");
        engine.index("b", "blue blue blue");
        if (!(engine.search("blue red", false, 1).equals(List.of(new Hit("b", 3))))) {
            throw new AssertionError(
                    "engine.search(\"blue red\",false,1).equals(List.of(new Hit(\"b\",3)))");
        }
        if (!(engine.search("BLUE red red", true, 3).equals(List.of(new Hit("a", 2))))) {
            throw new AssertionError(
                    "engine.search(\"BLUE red red\",true,3).equals(List.of(new Hit(\"a\",2)))");
        }
        if (!(engine.search("blue unknown", true, 3).isEmpty())) {
            throw new AssertionError("engine.search(\"blue unknown\",true,3).isEmpty()");
        }
    }

    private static void replaceAndRemove() {
        var engine = new SearchEngine();
        engine.index("p", "old");
        engine.index("p", "new");
        if (!(engine.search("old", false, 2).isEmpty())) {
            throw new AssertionError("engine.search(\"old\",false,2).isEmpty()");
        }
        if (!(engine.remove("p") && !engine.remove("p"))) {
            throw new AssertionError("engine.remove(\"p\")&&!engine.remove(\"p\")");
        }
        if (!(engine.search("new", false, 2).isEmpty())) {
            throw new AssertionError("engine.search(\"new\",false,2).isEmpty()");
        }
    }

    private static void stableTies() {
        var engine = new SearchEngine();
        engine.index("b", "SUN");
        engine.index("a", "Sun");
        if (!(engine.search("sun", false, 2).equals(List.of(new Hit("a", 1), new Hit("b", 1))))) {
            throw new AssertionError(
                    "engine.search(\"sun\",false,2).equals(List.of(new Hit(\"a\",1),new"
                            + " Hit(\"b\",1)))");
        }
        if (!(engine.search("!?", false, 2).isEmpty())) {
            throw new AssertionError("engine.search(\"!?\",false,2).isEmpty()");
        }
        assertThrows(IllegalArgumentException.class, () -> engine.search("sun", true, -1));
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void phrasesAndBooleanPrecedence() {
        var engine = new SearchEngine();
        engine.index("a", "red red blue");
        engine.index("b", "blue red");
        engine.index("c", "green");
        check(
                engine.page("\"red blue\" AND red OR green", ScoringStrategy.FREQUENCY, 0, 10)
                                .size()
                        == 2,
                "engine.page(\"\\\"red blue\\\" AND red OR"
                    + " green\",ScoringStrategy.FREQUENCY,0,10).size()==2");
        check(
                engine.page("\"red red\"", ScoringStrategy.BM25, 0, 1).size() == 1,
                "engine.page(\"\\\"red red\\\"\",ScoringStrategy.BM25,0,1).size()==1");
        assertThrows(
                IllegalArgumentException.class,
                () -> engine.page("red AND", ScoringStrategy.BM25, 0, 1));
    }

    private static void rankingAndPagination() {
        var engine = new SearchEngine();
        engine.index("a", "x x x x red");
        engine.index("b", "red");
        engine.index("c", "red", "longer text here");
        check(
                engine.page("red", ScoringStrategy.BM25, 0, 1).getFirst().id().equals("b"),
                "engine.page(\"red\",ScoringStrategy.BM25,0,1).getFirst().id().equals(\"b\")");
        check(
                engine.page("red", ScoringStrategy.TF_IDF.boostTitle(3), 0, 1)
                        .getFirst()
                        .id()
                        .equals("c"),
                "engine.page(\"red\",ScoringStrategy.TF_IDF.boostTitle(3),0,1).getFirst().id().equals(\"c\")");
        check(
                engine.page("red", ScoringStrategy.TF_IDF, 1, 2).size() == 1,
                "engine.page(\"red\",ScoringStrategy.TF_IDF,1,2).size()==1");
        check(
                engine.page("red", ScoringStrategy.TF_IDF, Integer.MAX_VALUE, 2).isEmpty(),
                "engine.page(\"red\",ScoringStrategy.TF_IDF,Integer.MAX_VALUE,2).isEmpty()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
