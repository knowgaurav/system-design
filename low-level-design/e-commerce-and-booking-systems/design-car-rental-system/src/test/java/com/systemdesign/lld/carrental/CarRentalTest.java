package com.systemdesign.lld.carrental;

import com.systemdesign.lld.carrental.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.carrental.enums.EquipmentType;
import com.systemdesign.lld.carrental.enums.PaymentMethod;
import com.systemdesign.lld.carrental.enums.ReservationStatus;
import com.systemdesign.lld.carrental.models.Bill;
import com.systemdesign.lld.carrental.models.Customer;
import com.systemdesign.lld.carrental.models.Equipment;
import com.systemdesign.lld.carrental.models.Location;
import com.systemdesign.lld.carrental.observers.EmailNotificationObserver;
import com.systemdesign.lld.carrental.observers.InvoiceObserver;
import com.systemdesign.lld.carrental.strategies.WeekendPricingStrategy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CarRentalTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("dateBoundaries", CarRentalTest::dateBoundaries);
        run("cancellation", CarRentalTest::cancellation);
        run("overlapFromBothSides", CarRentalTest::overlapFromBothSides);
        run("transferAndDamage", CarRentalTest::transferAndDamage);
        run("surge", CarRentalTest::surge);
        run("onePickup", ConcurrencyDemo::onePickup);
        run("invoiceAndReturn", CarRentalTest::invoiceAndReturn);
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

    private static void dateBoundaries() {
        var service = new CarRentalSystem();
        service.register("Van", 4500);
        var day = LocalDate.EPOCH;
        var booking = service.book("Van", "A", day, day.plusDays(2));
        if (!(booking.price() == 9000)) {
            throw new AssertionError("booking.price()==9000");
        }
        assertThrows(
                IllegalStateException.class,
                () -> service.book("Van", "B", day.plusDays(1), day.plusDays(4)));
        if (!(service.available(day.plusDays(2), day.plusDays(3)).size() == 1)) {
            throw new AssertionError(
                    "service.available(day.plusDays(2),day.plusDays(3)).size()==1");
        }
    }

    private static void cancellation() {
        var service = new CarRentalSystem();
        service.register("Van", 4500);
        var day = LocalDate.EPOCH;
        var rental = service.book("Van", "A", day, day.plusDays(1));
        if (!(!service.cancel(rental.id(), "B") && service.cancel(rental.id(), "A"))) {
            throw new AssertionError(
                    "!service.cancel(rental.id(),\"B\")&&service.cancel(rental.id(),\"A\")");
        }
        assertThrows(IllegalArgumentException.class, () -> service.available(day, day));
    }

    private static void overlapFromBothSides() {
        var service = new CarRentalSystem();
        var day = LocalDate.EPOCH;
        service.register("A", 100);
        service.register("B", 200);
        service.book("A", "X", day.plusDays(2), day.plusDays(4));
        if (!(service.available(day, day.plusDays(5)).equals(List.of("B")))) {
            throw new AssertionError(
                    "service.available(day,day.plusDays(5)).equals(List.of(\"B\"))");
        }
        if (!(service.available(day, day.plusDays(2)).size() == 2)) {
            throw new AssertionError("service.available(day,day.plusDays(2)).size()==2");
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

    private static void transferAndDamage() {
        var f = new CarRentalSystem();
        f.register("x", 100);
        var a = new Location("A");
        var b = new Location("B");
        f.transfer("x", a);
        var r = f.book("x", "A", LocalDate.EPOCH, LocalDate.EPOCH.plusDays(2));
        assertThrows(IllegalStateException.class, () -> f.transfer("x", b));
        f.pickup(r.id(), a, LocalDate.EPOCH);
        f.finish(r.id(), b, new CarRentalSystem.Damage("dent", 100));
        check(
                f.at(b).contains("x") && f.history("x").size() == 1 && f.points("A") == 2,
                "f.at(b).contains(\"x\")&&f.history(\"x\").size()==1&&f.points(\"A\")==2");
    }

    private static void surge() {
        var f = new CarRentalSystem();
        f.register("x", 100);
        f.register("y", 100);
        f.pricing(new WeekendPricingStrategy());
        f.book("x", "A", LocalDate.EPOCH, LocalDate.EPOCH.plusDays(1));
        check(
                f.book("y", "B", LocalDate.EPOCH, LocalDate.EPOCH.plusDays(1)).price() > 100,
                "f.book(\"y\",\"B\",LocalDate.EPOCH,LocalDate.EPOCH.plusDays(1)).price()>100");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void invoiceAndReturn() {
        var fleet = new CarRentalSystem();
        var customer = new Customer("Ana", "123");
        var site = new Location("Port");
        var invoices = new ArrayList<Bill>();
        var sent = new ArrayList<Bill>();
        fleet.observe(new InvoiceObserver(invoices::add));
        fleet.observe(new EmailNotificationObserver(sent::add));
        fleet.register("car", 100);
        fleet.transfer("car", site);
        var booking =
                fleet.book("car", customer.name(), LocalDate.EPOCH, LocalDate.EPOCH.plusDays(2));
        fleet.pickup(booking.id(), site, LocalDate.EPOCH);
        check(
                fleet.status(booking.id()) == ReservationStatus.ACTIVE,
                "fleet.status(booking.id())==ReservationStatus.ACTIVE");
        var bill = fleet.finish(booking.id(), site, new CarRentalSystem.Damage("dent", 10));
        check(
                fleet.status(booking.id()) == ReservationStatus.RETURNED
                        && invoices.equals(List.of(bill))
                        && sent.equals(invoices),
                "fleet.status(booking.id())==ReservationStatus.RETURNED&&invoices.equals(List.of(bill))&&sent.equals(invoices)");
        check(
                bill.total(List.of(new Equipment(EquipmentType.GPS, 5)), 2, PaymentMethod.CARD)
                        == bill.total() + 10,
                "bill.total(List.of(new"
                    + " Equipment(EquipmentType.GPS,5)),2,PaymentMethod.CARD)==bill.total()+10");
    }
}
