package com.systemdesign.lld.socialnetwork;

import com.systemdesign.lld.socialnetwork.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.socialnetwork.entities.Comment;
import com.systemdesign.lld.socialnetwork.entities.Post;
import com.systemdesign.lld.socialnetwork.entities.User;
import com.systemdesign.lld.socialnetwork.observer.UserNotifier;
import com.systemdesign.lld.socialnetwork.services.PostService;

import java.util.ArrayList;
import java.util.List;

public final class SocialNetworkTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("timeline", SocialNetworkTest::timeline);
        run("uniqueLikes", SocialNetworkTest::uniqueLikes);
        run("boundedFeed", SocialNetworkTest::boundedFeed);
        run("privacy", SocialNetworkTest::privacy);
        run("group", SocialNetworkTest::group);
        run("concurrentLikes", ConcurrencyDemo::concurrentLikes);
        run("commentNotification", SocialNetworkTest::commentNotification);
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

    private static void timeline() {
        var network = new SocialNetworkFacade();
        network.publish("A", "First");
        network.publish("B", "Next");
        network.publish("C", "Hidden");
        network.follow("A", "B");
        if (!(network.feed("A", 1).getFirst().author().equals("B"))) {
            throw new AssertionError("network.feed(\"A\",1).getFirst().author().equals(\"B\")");
        }
        network.unfollow("A", "B");
        if (!(network.feed("A", 9).size() == 1)) {
            throw new AssertionError("network.feed(\"A\",9).size()==1");
        }
    }

    private static void uniqueLikes() {
        var network = new SocialNetworkFacade();
        long id = network.publish("A", "Hello");
        network.like("B", id);
        network.like("B", id);
        if (!(network.feed("A", 1).getFirst().likes() == 1)) {
            throw new AssertionError("network.feed(\"A\",1).getFirst().likes()==1");
        }
        assertThrows(IllegalArgumentException.class, () -> network.like("C", 99));
    }

    private static void boundedFeed() {
        var network = new SocialNetworkFacade();
        network.follow("A", "B");
        network.follow("A", "B");
        network.publish("B", "one");
        network.publish("A", "two");
        network.publish("B", "three");
        if (!(network.feed("A", 2).stream()
                .map(Post::text)
                .toList()
                .equals(List.of("three", "two")))) {
            throw new AssertionError(
                    "network.feed(\"A\",2).stream().map(Post::text).toList().equals(List.of(\"three\",\"two\"))");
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

    private static void privacy() {
        var s = new SocialNetworkFacade();
        s.invite("A", "B");
        s.accept("B", "A");
        s.post("A", "News", "friends");
        s.post("A", "Diary", "private");
        check(
                s.feed("B", 9).size() == 1 && s.feed("C", 9).isEmpty(),
                "s.feed(\"B\",9).size()==1&&s.feed(\"C\",9).isEmpty()");
    }

    private static void group() {
        var s = new SocialNetworkFacade();
        s.join("group", "A");
        long p = s.post("A", "Private", "group");
        assertThrows(IllegalArgumentException.class, () -> s.like("B", p));
        s.join("group", "B");
        s.like("B", p);
        s.page("Public", "Hello");
        check(s.ranked("B", 1).getFirst().id() == p, "s.ranked(\"B\",1).getFirst().id()==p");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void commentNotification() {
        var service = new PostService();
        var author = new User("Rita");
        var post = new Post(1, author.name(), "Hello", 0);
        var inbox = new ArrayList<Post>();
        service.observe(new UserNotifier(inbox::add));
        var comment = new Comment("Lee", "Hi");
        service.add(post, comment);
        check(
                service.comments(post.id()).equals(List.of(comment)) && inbox.equals(List.of(post)),
                "service.comments(post.id()).equals(List.of(comment))&&inbox.equals(List.of(post))");
    }
}
