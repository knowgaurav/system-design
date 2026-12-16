package com.systemdesign.lld.chat;

import com.systemdesign.lld.chat.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.chat.entities.User;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class ChatRoomTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("independentCursors", ChatRoomTest::independentCursors);
        run("membership", ChatRoomTest::membership);
        run("historyDoesNotMarkRead", ChatRoomTest::historyDoesNotMarkRead);
        run("removeUser", ChatRoomTest::removeUser);
        run("typingExpiry", ChatRoomTest::typingExpiry);
        run("messageSequence", ConcurrencyDemo::messageSequence);
        run("sharedDirectConversation", ChatRoomTest::sharedDirectConversation);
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

    private static void independentCursors() {
        var chat = new Chat(Set.of("A", "B", "C"));
        var first = chat.send("A", "Hi");
        chat.send("B", "Hello");
        if (!(chat.readNew("B").equals(List.of(first)))) {
            throw new AssertionError("chat.readNew(\"B\").equals(List.of(first))");
        }
        if (!(chat.readNew("B").isEmpty() && chat.readNew("C").size() == 2)) {
            throw new AssertionError(
                    "chat.readNew(\"B\").isEmpty()&&chat.readNew(\"C\").size()==2");
        }
        if (!(chat.history("A", 1, 1).getFirst().sequence() == 2)) {
            throw new AssertionError("chat.history(\"A\",1,1).getFirst().sequence()==2");
        }
    }

    private static void membership() {
        var chat = new Chat(Set.of("A", "B"));
        assertThrows(IllegalArgumentException.class, () -> chat.send("C", "Hi"));
        assertThrows(IllegalArgumentException.class, () -> chat.history("C", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> chat.send("A", " "));
    }

    private static void historyDoesNotMarkRead() {
        var room = new Chat(Set.of("A", "B"));
        room.send("A", "One");
        room.send("A", "Two");
        var page = room.history("B", 0, 1);
        if (!(page.size() == 1 && room.readNew("B").size() == 2)) {
            throw new AssertionError("page.size()==1&&room.readNew(\"B\").size()==2");
        }
        assertThrows(UnsupportedOperationException.class, () -> page.clear());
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

    private static void removeUser() {
        var c = new GroupChat("A", Set.of("A", "B"));
        assertThrows(IllegalArgumentException.class, () -> c.remove("B", "A"));
        c.remove("A", "B");
        assertThrows(IllegalArgumentException.class, () -> c.send("B", "hello"));
    }

    private static void typingExpiry() {
        var c = new OneToOneChat("A", "B");
        c.typing("A", Instant.EPOCH);
        check(
                c.typingAt("B", Instant.EPOCH).equals(List.of("A"))
                        && c.typingAt("B", Instant.EPOCH.plusSeconds(5)).isEmpty(),
                "c.typingAt(\"B\",Instant.EPOCH).equals(List.of(\"A\"))&&c.typingAt(\"B\",Instant.EPOCH.plusSeconds(5)).isEmpty()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void sharedDirectConversation() {
        var service = new ChatService();
        var ana = new User("Ana");
        var ben = new User("Ben");
        var direct = service.between(ana, ben);
        direct.send(ana.id(), "hi");
        check(
                service.between(ben, ana).readNew(ben.id()).size() == 1,
                "service.between(ben,ana).readNew(ben.id()).size()==1");
        check(
                service.between(ana, ben).readNew(ben.id()).isEmpty(),
                "service.between(ana,ben).readNew(ben.id()).isEmpty()");
    }
}
