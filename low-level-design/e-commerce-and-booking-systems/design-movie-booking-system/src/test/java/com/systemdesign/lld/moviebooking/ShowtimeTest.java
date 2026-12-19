package com.systemdesign.lld.moviebooking;

import com.systemdesign.lld.moviebooking.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.moviebooking.enums.SeatStatus;
import com.systemdesign.lld.moviebooking.models.Cinema;
import com.systemdesign.lld.moviebooking.models.City;
import com.systemdesign.lld.moviebooking.models.Movie;
import com.systemdesign.lld.moviebooking.models.Screen;
import com.systemdesign.lld.moviebooking.models.Show;
import com.systemdesign.lld.moviebooking.models.User;
import com.systemdesign.lld.moviebooking.strategies.payment.CreditCardPaymentStrategy;
import com.systemdesign.lld.moviebooking.strategies.pricing.WeekdayPricingStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class ShowtimeTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("allOrNothing", ShowtimeTest::allOrNothing);
        run("expiration", ShowtimeTest::expiration);
        run(
                "expiredTokenCannotSellReassignedSeat",
                ShowtimeTest::expiredTokenCannotSellReassignedSeat);
        run("latePayment", ShowtimeTest::latePayment);
        run("refundAndDemand", ShowtimeTest::refundAndDemand);
        run("sameSeat", ConcurrencyDemo::sameSeat);
        run("movieToSeat", ShowtimeTest::movieToSeat);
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

    private static void allOrNothing() {
        var show = new SeatLockManager(Set.of("A", "B"), Duration.ofMinutes(5));
        var hold = show.reserve("M", Set.of("A"), Instant.EPOCH);
        assertThrows(
                IllegalStateException.class,
                () -> show.reserve("R", Set.of("A", "B"), Instant.EPOCH));
        if (!(show.available(Instant.EPOCH).equals(Set.of("B")))) {
            throw new AssertionError("show.available(Instant.EPOCH).equals(Set.of(\"B\"))");
        }
        show.confirm(hold.token(), Instant.EPOCH);
        if (!(!show.available(hold.expires()).contains("A"))) {
            throw new AssertionError("!show.available(hold.expires()).contains(\"A\")");
        }
    }

    private static void expiration() {
        var show = new SeatLockManager(Set.of("A"), Duration.ofMinutes(5));
        var hold = show.reserve("M", Set.of("A"), Instant.EPOCH);
        assertThrows(IllegalStateException.class, () -> show.confirm(hold.token(), hold.expires()));
        if (!(show.available(hold.expires()).contains("A"))) {
            throw new AssertionError("show.available(hold.expires()).contains(\"A\")");
        }
    }

    private static void expiredTokenCannotSellReassignedSeat() {
        var show = new SeatLockManager(Set.of("A"), Duration.ofSeconds(10));
        var old = show.reserve("M", Set.of("A"), Instant.EPOCH);
        var fresh = show.reserve("R", Set.of("A"), old.expires());
        assertThrows(IllegalStateException.class, () -> show.confirm(old.token(), old.expires()));
        if (!(show.confirm(fresh.token(), old.expires()).customer().equals("R"))) {
            throw new AssertionError(
                    "show.confirm(fresh.token(),old.expires()).customer().equals(\"R\")");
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

    private static void latePayment() {
        var manager =
                new BookingManager(
                        new Show(new Screen(List.of("A"), 2), Instant.EPOCH.plusSeconds(7200), 100),
                        Duration.ofSeconds(5),
                        new WeekdayPricingStrategy());
        var card = new CreditCardPaymentStrategy(500);
        var h = manager.reserve("A", 2, Instant.EPOCH).orElseThrow();
        check(
                manager.reserve("B", 1, Instant.EPOCH).isEmpty(),
                "manager.reserve(\"B\",1,Instant.EPOCH).isEmpty()");
        assertThrows(IllegalStateException.class, () -> manager.pay(h.token(), h::expires, card));
        check(
                card.balance() == 500 && manager.promote(h.expires()).isPresent(),
                "card.balance()==500&&manager.promote(h.expires()).isPresent()");
    }

    private static void refundAndDemand() {
        var m =
                new BookingManager(
                        new Show(new Screen(List.of("R"), 4), Instant.EPOCH.plusSeconds(7200), 100),
                        Duration.ofMinutes(5),
                        new WeekdayPricingStrategy());
        var card = new CreditCardPaymentStrategy(500);
        var first = m.reserve("A", 3, Instant.EPOCH).orElseThrow();
        m.pay(first.token(), () -> Instant.EPOCH, card);
        var last = m.reserve("B", 1, Instant.EPOCH).orElseThrow();
        check(
                m.pay(last.token(), () -> Instant.EPOCH, card).price() > 100,
                "m.pay(last.token(),()->Instant.EPOCH,card).price()>100");
        m.cancel(first.token(), Instant.EPOCH, card);
        assertThrows(
                IllegalStateException.class,
                () -> m.cancel(last.token(), Instant.EPOCH.plusSeconds(3700), card));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void movieToSeat() {
        var movie = new Movie("Light", Duration.ofMinutes(95));
        var cinema = new Cinema("Central", new City("Leeds"), List.of(new Screen(List.of("A"), 2)));
        var service = new MovieBookingService();
        var show = new Show(cinema.screens().getFirst(), Instant.EPOCH.plusSeconds(600), 400);
        service.add(movie, show);
        check(
                service.upcoming(movie, Instant.EPOCH).equals(List.of(show)),
                "service.upcoming(movie,Instant.EPOCH).equals(List.of(show))");
        var manager = new SeatLockManager(Set.of("A1"), Duration.ofMinutes(1));
        var viewer = new User("Jo");
        var hold = manager.reserve(viewer.name(), Set.of("A1"), Instant.EPOCH);
        check(
                manager.status("A1", Instant.EPOCH) == SeatStatus.HELD,
                "manager.status(\"A1\",Instant.EPOCH)==SeatStatus.HELD");
        manager.confirm(hold.token(), Instant.EPOCH);
        check(
                manager.status("A1", Instant.EPOCH) == SeatStatus.BOOKED,
                "manager.status(\"A1\",Instant.EPOCH)==SeatStatus.BOOKED");
    }
}
