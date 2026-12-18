package com.systemdesign.lld.amazonlocker;

import com.systemdesign.lld.amazonlocker.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.amazonlocker.enums.LockerSize;
import com.systemdesign.lld.amazonlocker.enums.LockerStatus;
import com.systemdesign.lld.amazonlocker.enums.PackageStatus;
import com.systemdesign.lld.amazonlocker.models.Locker;
import com.systemdesign.lld.amazonlocker.models.LockerLocation;
import com.systemdesign.lld.amazonlocker.models.LockerSystem;
import com.systemdesign.lld.amazonlocker.models.Package;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LockerHubTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("oneTimeCode", LockerHubTest::oneTimeCode);
        run("expiration", LockerHubTest::expiration);
        run("reuseAfterCollection", LockerHubTest::reuseAfterCollection);
        run("placement", LockerHubTest::placement);
        run("refundOnce", LockerHubTest::refundOnce);
        run("allocationRace", ConcurrencyDemo::allocationRace);
        run("branchPickup", LockerHubTest::branchPickup);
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

    private static void oneTimeCode() {
        var hub =
                new LockerSystem(
                        Map.of("B", LockerSize.SMALL, "A", LockerSize.LARGE), Duration.ofDays(1));
        var pickup = hub.store("P", LockerSize.SMALL, Instant.EPOCH);
        if (!(pickup.locker().equals("B"))) {
            throw new AssertionError("pickup.locker().equals(\"B\")");
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> hub.collect("B", UUID.randomUUID(), Instant.EPOCH));
        if (!(hub.collect("B", pickup.code(), Instant.EPOCH).equals("P"))) {
            throw new AssertionError(
                    "hub.collect(\"B\",pickup.code(),Instant.EPOCH).equals(\"P\")");
        }
        assertThrows(
                IllegalArgumentException.class,
                () -> hub.collect("B", pickup.code(), Instant.EPOCH));
    }

    private static void expiration() {
        var hub = new LockerSystem(Map.of("A", LockerSize.LARGE), Duration.ofHours(1));
        var pickup = hub.store("P", LockerSize.LARGE, Instant.EPOCH);
        assertThrows(
                IllegalArgumentException.class,
                () -> hub.collect("A", pickup.code(), pickup.expires()));
        assertThrows(
                IllegalStateException.class,
                () -> hub.store("Q", LockerSize.SMALL, pickup.expires()));
        if (!(hub.removeExpired(pickup.expires()).equals(List.of("P")))) {
            throw new AssertionError("hub.removeExpired(pickup.expires()).equals(List.of(\"P\"))");
        }
    }

    private static void reuseAfterCollection() {
        var hub = new LockerSystem(Map.of("A", LockerSize.MEDIUM), Duration.ofHours(1));
        var first = hub.store("One", LockerSize.SMALL, Instant.EPOCH);
        hub.collect("A", first.code(), Instant.EPOCH);
        var second = hub.store("Two", LockerSize.MEDIUM, Instant.EPOCH);
        assertThrows(
                IllegalArgumentException.class,
                () -> hub.collect("A", first.code(), Instant.EPOCH));
        if (!(hub.collect("A", second.code(), Instant.EPOCH).equals("Two"))) {
            throw new AssertionError(
                    "hub.collect(\"A\",second.code(),Instant.EPOCH).equals(\"Two\")");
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

    private static void placement() {
        var hub =
                new LockerSystem(
                        Map.of("A", LockerSize.LARGE, "B", LockerSize.SMALL), Duration.ofDays(1));
        check(
                hub.store("A", LockerSize.SMALL, Instant.EPOCH, m -> Comparator.naturalOrder())
                        .locker()
                        .equals("A"),
                "hub.store(\"A\",LockerSize.SMALL,Instant.EPOCH,m->Comparator.naturalOrder()).locker().equals(\"A\")");
    }

    private static void refundOnce() {
        var hub = new LockerSystem(Map.of("A", LockerSize.LARGE), Duration.ofDays(1));
        var p = hub.store("a", LockerSize.SMALL, Instant.EPOCH);
        hub.collect("A", p.code(), Instant.EPOCH);
        var r = hub.returnItem("a", LockerSize.SMALL, 100, Instant.EPOCH);
        check(hub.approve(r) == 100, "hub.approve(r)==100");
        assertThrows(IllegalStateException.class, () -> hub.approve(r));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void branchPickup() {
        var location =
                new LockerLocation(
                        "Park", List.of(new Locker("A", LockerSize.LARGE, LockerStatus.FREE)));
        var system = location.open(Duration.ofDays(1));
        var parcel = new Package("box", LockerSize.MEDIUM, PackageStatus.STORED);
        var code = system.store(parcel.id(), parcel.size(), Instant.EPOCH);
        check(
                system.collect("A", code.code(), Instant.EPOCH).equals(parcel.id()),
                "system.collect(\"A\",code.code(),Instant.EPOCH).equals(parcel.id())");
    }
}
