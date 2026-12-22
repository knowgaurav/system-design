package com.systemdesign.lld.logging;

import com.systemdesign.lld.logging.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.logging.entities.LogMessage;
import com.systemdesign.lld.logging.enums.LogLevel;
import com.systemdesign.lld.logging.extensions.RotatingFile;
import com.systemdesign.lld.logging.strategies.appender.LogAppender;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class LoggerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("lazyFiltering", LoggerTest::lazyFiltering);
        run("failureIsolation", LoggerTest::failureIsolation);
        run("severityThresholds", LoggerTest::severityThresholds);
        run("hierarchy", LoggerTest::hierarchy);
        run("bothRotationTriggers", LoggerTest::bothRotationTriggers);
        run("shutdownDrain", ConcurrencyDemo::shutdownDrain);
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

    private static void lazyFiltering() {
        var logger = new Logger(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        var log = new ArrayList<LogMessage>();
        var calls = new AtomicInteger();
        logger.add(LogLevel.INFO, log::add);
        logger.add(LogLevel.ERROR, log::add);
        logger.log(
                LogLevel.DEBUG,
                () -> {
                    throw new AssertionError();
                });
        logger.log(LogLevel.ERROR, () -> "Event " + calls.incrementAndGet());
        if (!(log.size() == 2 && log.getFirst() == log.getLast() && calls.get() == 1)) {
            throw new AssertionError(
                    "log.size()==2&&log.getFirst()==log.getLast()&&calls.get()==1");
        }
        if (!(log.getFirst().timestamp().equals(Instant.EPOCH))) {
            throw new AssertionError("log.getFirst().timestamp().equals(Instant.EPOCH)");
        }
    }

    private static void failureIsolation() {
        var logger = new Logger(Clock.systemUTC());
        var log = new ArrayList<LogMessage>();
        logger.add(
                LogLevel.DEBUG,
                event -> {
                    throw new IllegalStateException();
                });
        logger.add(LogLevel.INFO, log::add);
        assertThrows(
                IllegalStateException.class,
                () -> logger.log(LogLevel.INFO, () -> "still delivered"));
        if (!(log.size() == 1)) {
            throw new AssertionError("log.size()==1");
        }
    }

    private static void severityThresholds() {
        var logger = new Logger(Clock.systemUTC());
        var log = new ArrayList<LogMessage>();
        var alerts = new ArrayList<LogMessage>();
        logger.add(LogLevel.DEBUG, log::add);
        logger.add(LogLevel.WARN, alerts::add);
        logger.log(LogLevel.INFO, () -> "start");
        logger.log(LogLevel.WARN, () -> "retry");
        if (!(log.size() == 2 && alerts.size() == 1)) {
            throw new AssertionError("log.size()==2&&alerts.size()==1");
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

    private static void hierarchy() {
        var parent = new Logger(Clock.systemUTC());
        var child = new Logger(Clock.systemUTC());
        var n = new AtomicInteger();
        parent.add(LogLevel.INFO, e -> n.incrementAndGet());
        child.add(LogLevel.INFO, LogAppender.filter("yes", e -> n.incrementAndGet()));
        var m = new LogManager();
        m.register("", parent, true);
        m.register("api", child, true);
        m.write("api.get", LogLevel.INFO, "yes");
        m.register("api", child, false);
        m.write("api", LogLevel.INFO, "no");
        check(n.get() == 2, "n.get()==2");
    }

    private static void bothRotationTriggers() {
        try {
            var dir = Files.createTempDirectory("log-test");
            try {
                var out = new RotatingFile(dir, 5, Duration.ofSeconds(2), LogMessage::message);
                var msg = new LogMessage(Instant.EPOCH, LogLevel.INFO, "abc");
                out.append(msg);
                out.append(msg);
                out.append(new LogMessage(Instant.EPOCH.plusSeconds(2), LogLevel.INFO, "x"));
                check(
                        Files.exists(dir.resolve("part-3.log")),
                        "Files.exists(dir.resolve(\"part-3.log\"))");
            } finally {
                try (var files = Files.list(dir)) {
                    for (Path p : files.toList()) {
                        Files.delete(p);
                    }
                }
                Files.delete(dir);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
