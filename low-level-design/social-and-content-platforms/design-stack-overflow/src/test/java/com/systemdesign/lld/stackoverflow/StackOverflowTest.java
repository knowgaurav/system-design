package com.systemdesign.lld.stackoverflow;

import com.systemdesign.lld.stackoverflow.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.stackoverflow.entities.Tag;
import com.systemdesign.lld.stackoverflow.entities.User;
import com.systemdesign.lld.stackoverflow.enums.VoteType;
import com.systemdesign.lld.stackoverflow.strategy.KeywordSearchStrategy;
import com.systemdesign.lld.stackoverflow.strategy.TagSearchStrategy;
import com.systemdesign.lld.stackoverflow.strategy.UserSearchStrategy;

import java.util.List;
import java.util.Set;

public final class StackOverflowTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("voteReplacement", StackOverflowTest::voteReplacement);
        run("acceptedFirst", StackOverflowTest::acceptedFirst);
        run("retractVote", StackOverflowTest::retractVote);
        run("edits", StackOverflowTest::edits);
        run("acceptanceTransfer", StackOverflowTest::acceptanceTransfer);
        run("parallelVotes", ConcurrencyDemo::parallelVotes);
        run("voteAndSearch", StackOverflowTest::voteAndSearch);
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

    private static void voteReplacement() {
        var site = new StackOverflowService();
        long q = site.ask("A", "How?", Set.of("java"));
        long a = site.answer(q, "B", "Use a set");
        site.vote(q, a, "A", 1);
        site.vote(q, a, "A", -1);
        if (!(site.answers(q).getFirst().score() == -1)) {
            throw new AssertionError("site.answers(q).getFirst().score()==-1");
        }
        assertThrows(IllegalArgumentException.class, () -> site.vote(q, a, "B", 1));
        if (!(site.tagged("java").equals(List.of(q)))) {
            throw new AssertionError("site.tagged(\"java\").equals(List.of(q))");
        }
    }

    private static void acceptedFirst() {
        var site = new StackOverflowService();
        long q = site.ask("A", "How?", Set.of());
        site.answer(q, "B", "First");
        long last = site.answer(q, "C", "Second");
        assertThrows(IllegalArgumentException.class, () -> site.accept(q, last, "B"));
        site.accept(q, last, "A");
        if (!(site.answers(q).getFirst().id() == last)) {
            throw new AssertionError("site.answers(q).getFirst().id()==last");
        }
    }

    private static void retractVote() {
        var site = new StackOverflowService();
        long q = site.ask("A", "Where?", Set.of("java"));
        long a = site.answer(q, "B", "Here");
        site.vote(q, a, "C", 1);
        site.vote(q, a, "D", 1);
        site.vote(q, a, "C", 0);
        if (!(site.answers(q).getFirst().score() == 1)) {
            throw new AssertionError("site.answers(q).getFirst().score()==1");
        }
        assertThrows(IllegalArgumentException.class, () -> site.vote(q, a, "D", 2));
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

    private static void edits() {
        var f = new StackOverflowService();
        long q = f.ask("A", "Old", Set.of("java"));
        f.edit(q, q, "A", "New");
        check(
                f.history(q).equals(List.of("Old"))
                        && f.search(new KeywordSearchStrategy(), "new").contains(q),
                "f.history(q).equals(List.of(\"Old\"))&&f.search(new"
                    + " KeywordSearchStrategy(),\"new\").contains(q)");
        assertThrows(IllegalArgumentException.class, () -> f.edit(q, q, "B", "Bad"));
    }

    private static void acceptanceTransfer() {
        var f = new StackOverflowService();
        long q = f.ask("A", "Title", Set.of());
        long b = f.answer(q, "B", "X"), c = f.answer(q, "C", "Y");
        f.accept(q, b, "A");
        f.accept(q, c, "A");
        check(
                f.points("B") == 0 && f.badges("C").contains("Contributor"),
                "f.points(\"B\")==0&&f.badges(\"C\").contains(\"Contributor\")");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void voteAndSearch() {
        var site = new StackOverflowService();
        var author = new User("Jo");
        var tag = new Tag("java");
        var q = site.ask(author.name(), "How does a lock work?", Set.of(tag.name()));
        var answer = site.answer(q, "Lee", "Exclusive access");
        site.vote(q, answer, author, VoteType.UP);
        check(site.points("Lee") == 10, "site.points(\"Lee\")==10");
        site.vote(q, answer, author, VoteType.REMOVE);
        check(site.points("Lee") == 0, "site.points(\"Lee\")==0");
        check(
                site.search(new UserSearchStrategy(), author.name()).equals(List.of(q)),
                "site.search(new UserSearchStrategy(),author.name()).equals(List.of(q))");
        check(
                site.search(new TagSearchStrategy(), tag.name()).equals(List.of(q)),
                "site.search(new TagSearchStrategy(),tag.name()).equals(List.of(q))");
    }
}
