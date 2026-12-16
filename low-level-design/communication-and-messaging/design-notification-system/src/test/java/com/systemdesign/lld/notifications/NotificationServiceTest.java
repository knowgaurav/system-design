package com.systemdesign.lld.notifications;

import com.systemdesign.lld.notifications.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.notifications.extensions.Outbox;
import com.systemdesign.lld.notifications.factory.NotificationFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NotificationServiceTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("fallbackAndDuplicate", NotificationServiceTest::fallbackAndDuplicate);
        run("retryAfterFailure", NotificationServiceTest::retryAfterFailure);
        run("stopAtFirstSuccess", NotificationServiceTest::stopAtFirstSuccess);
        run("deadLetter", NotificationServiceTest::deadLetter);
        run("optOut", NotificationServiceTest::optOut);
        run("oneDelivery", ConcurrencyDemo::oneDelivery);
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

    private static void fallbackAndDuplicate() {
        var service = new NotificationService();
        var delivered = new ArrayList<String>();
        service.register("push", (u, m) -> false);
        service.register("mail", (u, m) -> delivered.add(u + m));
        service.prefer("A", List.of("push", "mail"));
        if (!(service.send("1", "A", "Hi") && service.send("1", "A", "Hi"))) {
            throw new AssertionError(
                    "service.send(\"1\",\"A\",\"Hi\")&&service.send(\"1\",\"A\",\"Hi\")");
        }
        if (!(delivered.equals(List.of("AHi")))) {
            throw new AssertionError("delivered.equals(List.of(\"AHi\"))");
        }
        assertThrows(IllegalArgumentException.class, () -> service.send("1", "A", "Other"));
    }

    private static void retryAfterFailure() {
        var service = new NotificationService();
        if (!(!service.send("1", "A", "Hi"))) {
            throw new AssertionError("!service.send(\"1\",\"A\",\"Hi\")");
        }
        assertThrows(IllegalArgumentException.class, () -> service.prefer("A", List.of("sms")));
        service.register("sms", (u, m) -> true);
        service.prefer("A", List.of("sms"));
        if (!(service.send("1", "A", "Hi"))) {
            throw new AssertionError("service.send(\"1\",\"A\",\"Hi\")");
        }
    }

    private static void stopAtFirstSuccess() {
        var service = new NotificationService();
        service.register("mail", (u, m) -> true);
        service.register(
                "sms",
                (u, m) -> {
                    throw new AssertionError();
                });
        service.prefer("A", List.of("mail", "sms"));
        if (!(service.send("first", "A", "Hello"))) {
            throw new AssertionError("service.send(\"first\",\"A\",\"Hello\")");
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

    private static void deadLetter() {
        var s = new NotificationService();
        var box = new Outbox(s, 3);
        box.schedule(NotificationFactory.render("1", "T", "Hello", Map.of()), Instant.EPOCH);
        box.poll(Instant.EPOCH);
        box.poll(Instant.EPOCH.plusSeconds(1));
        box.poll(Instant.EPOCH.plusSeconds(2));
        check(box.deadLetters().isEmpty(), "box.deadLetters().isEmpty()");
        box.poll(Instant.EPOCH.plusSeconds(3));
        check(box.deadLetters().size() == 1, "box.deadLetters().size()==1");
    }

    private static void optOut() {
        var s = new NotificationService();
        s.register("mail", (to, text) -> true);
        s.prefer("A", List.of("mail"));
        s.optOut("A", "mail");
        check(!s.send("1", "A", "test"), "!s.send(\"1\",\"A\",\"test\")");
        assertThrows(
                IllegalArgumentException.class,
                () -> NotificationFactory.render("a", "X", "{missing}", Map.of()));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
