package com.systemdesign.lld.linkedin;

import com.systemdesign.lld.linkedin.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.linkedin.enums.ConnectionStatus;
import com.systemdesign.lld.linkedin.models.Comment;
import com.systemdesign.lld.linkedin.models.Member;
import com.systemdesign.lld.linkedin.models.Profile;
import com.systemdesign.lld.linkedin.services.ConnectionService;
import com.systemdesign.lld.linkedin.strategy.ChronologicalSortStrategy;

import java.util.List;
import java.util.Set;

public final class LinkedInTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("secondDegree", LinkedInTest::secondDegree);
        run("invalidInvite", LinkedInTest::invalidInvite);
        run("mutualRanking", LinkedInTest::mutualRanking);
        run("applications", LinkedInTest::applications);
        run("messagesAndSkills", LinkedInTest::messagesAndSkills);
        run("parallelLikes", ConcurrencyDemo::parallelLikes);
        run("connectionToFeed", LinkedInTest::connectionToFeed);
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

    private static void secondDegree() {
        var site = new LinkedInSystem();
        for (String name : List.of("A", "B", "C")) {
            site.register(new Profile(name, Set.of("Java")));
        }
        site.invite("A", "B");
        site.accept("B", "A");
        site.invite("B", "C");
        site.accept("C", "B");
        if (!(site.suggest("C").equals(List.of("A")))) {
            throw new AssertionError("site.suggest(\"C\").equals(List.of(\"A\"))");
        }
        if (!(site.search("Java").size() == 3)) {
            throw new AssertionError("site.search(\"Java\").size()==3");
        }
    }

    private static void invalidInvite() {
        var site = new LinkedInSystem();
        site.register(new Profile("A", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> site.invite("A", "A"));
        assertThrows(IllegalStateException.class, () -> site.accept("A", "B"));
    }

    private static void mutualRanking() {
        var site = new LinkedInSystem();
        for (String user : List.of("M", "A", "B", "X", "Z")) {
            site.register(new Profile(user, Set.of()));
        }
        for (String pair : List.of("MA", "MB", "AX", "AZ", "BZ")) {
            String from = pair.substring(0, 1), to = pair.substring(1);
            site.invite(from, to);
            site.accept(to, from);
        }
        if (!(site.suggest("M").equals(List.of("Z", "X")))) {
            throw new AssertionError("site.suggest(\"M\").equals(List.of(\"Z\",\"X\"))");
        }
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

    private static void applications() {
        var s = new LinkedInSystem();
        s.register(new Profile("Raj", Set.of()));
        int id = s.postJob("Raj", "Designer");
        check(
                s.apply(id, "Raj") && !s.apply(id, "Raj") && s.profiles("AJ").size() == 1,
                "s.apply(id,\"Raj\")&&!s.apply(id,\"Raj\")&&s.profiles(\"AJ\").size()==1");
    }

    private static void messagesAndSkills() {
        var s = new LinkedInSystem();
        for (String u : List.of("A", "B")) {
            s.register(new Profile(u, Set.of("Go")));
        }
        assertThrows(IllegalArgumentException.class, () -> s.send("A", "B", "hi"));
        s.invite("A", "B");
        s.accept("B", "A");
        s.recommend("A", "B", "Helpful");
        check(
                s.endorse("A", "B", "Go") == 1 && s.recommendations("B").size() == 1,
                "s.endorse(\"A\",\"B\",\"Go\")==1&&s.recommendations(\"B\").size()==1");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void connectionToFeed() {
        var site = new LinkedInSystem();
        var member = new Member(new Profile("A", Set.of("Java")), List.of(), List.of());
        site.register(member.profile());
        site.register(new Profile("B", Set.of("Java")));
        var connections = new ConnectionService(site);
        var request = connections.connect(member.profile().name(), "B");
        check(
                connections.accept(request).status() == ConnectionStatus.ACCEPTED,
                "connections.accept(request).status()==ConnectionStatus.ACCEPTED");
        var feed = site.news();
        feed.publish("A", "First");
        var id = feed.publish("A", "Second");
        var reply = new Comment("B", "Hi");
        feed.reply(id, reply);
        check(
                feed.replies(id).equals(List.of(reply))
                        && feed.feed(new ChronologicalSortStrategy()).posts().getFirst().id() == id,
                "feed.replies(id).equals(List.of(reply))&&feed.feed(new"
                    + " ChronologicalSortStrategy()).posts().getFirst().id()==id");
    }
}
