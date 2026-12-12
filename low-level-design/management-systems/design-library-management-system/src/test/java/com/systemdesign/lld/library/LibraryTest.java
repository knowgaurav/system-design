package com.systemdesign.lld.library;

import com.systemdesign.lld.library.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.library.entities.Book;
import com.systemdesign.lld.library.entities.BookCopy;
import com.systemdesign.lld.library.entities.Member;
import com.systemdesign.lld.library.extensions.FinePolicy;
import com.systemdesign.lld.library.factory.ItemFactory;
import com.systemdesign.lld.library.services.TransactionService;
import com.systemdesign.lld.library.states.CheckedOutState;
import com.systemdesign.lld.library.strategy.SearchByTitleStrategy;

import java.time.LocalDate;

public final class LibraryTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("copyAvailability", LibraryTest::copyAvailability);
        run("lateReturn", LibraryTest::lateReturn);
        run("dueDate", LibraryTest::dueDate);
        run("holdsAndFines", LibraryTest::holdsAndFines);
        run("licenseExpiry", LibraryTest::licenseExpiry);
        run("limitedDownloads", ConcurrencyDemo::limitedDownloads);
        run("titleSearchAndCheckout", LibraryTest::titleSearchAndCheckout);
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

    private static void copyAvailability() {
        var library = new TransactionService(7, 1);
        library.add(new BookCopy("a", "Dune", "Herbert"));
        library.add(new BookCopy("b", "Dune", "Herbert"));
        library.borrow("a", "M", LocalDate.EPOCH);
        if (!(library.available("herB").size() == 1)) {
            throw new AssertionError("library.available(\"herB\").size()==1");
        }
        assertThrows(IllegalStateException.class, () -> library.borrow("a", "N", LocalDate.EPOCH));
        assertThrows(IllegalStateException.class, () -> library.borrow("b", "M", LocalDate.EPOCH));
    }

    private static void lateReturn() {
        var library = new TransactionService(7, 2);
        library.add(new BookCopy("a", "Dune", "Herbert"));
        library.borrow("a", "M", LocalDate.EPOCH);
        if (!(library.checkIn("a", LocalDate.EPOCH.plusDays(10)) == 3)) {
            throw new AssertionError("library.checkIn(\"a\",LocalDate.EPOCH.plusDays(10))==3");
        }
        assertThrows(IllegalArgumentException.class, () -> library.checkIn("a", LocalDate.EPOCH));
        if (!(library.available("Dune").size() == 1)) {
            throw new AssertionError("library.available(\"Dune\").size()==1");
        }
    }

    private static void dueDate() {
        var library = new TransactionService(14, 1);
        var copy = new BookCopy("1", "River", "Sam");
        library.add(copy);
        assertThrows(IllegalArgumentException.class, () -> library.add(copy));
        var loan = library.borrow("1", "Ada", LocalDate.EPOCH);
        assertThrows(
                IllegalArgumentException.class,
                () -> library.checkIn("1", LocalDate.EPOCH.minusDays(1)));
        if (!(library.checkIn("1", loan.due()) == 0)) {
            throw new AssertionError("library.checkIn(\"1\",loan.due())==0");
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

    private static void holdsAndFines() {
        var d = new LibraryManagementSystem(14, 5, FinePolicy.daily(25));
        d.add(new BookCopy("1", "A", "Lee"));
        d.add(new BookCopy("2", "B", "Lee"));
        d.hold("1", "A");
        assertThrows(IllegalStateException.class, () -> d.borrow("1", "B", LocalDate.EPOCH));
        d.borrow("1", "A", LocalDate.EPOCH);
        check(
                d.recommend("A").size() == 1 && d.checkIn("1", LocalDate.EPOCH.plusDays(15)) == 25,
                "d.recommend(\"A\").size()==1&&d.checkIn(\"1\",LocalDate.EPOCH.plusDays(15))==25");
    }

    private static void licenseExpiry() {
        var d = new LibraryManagementSystem(14, 5, FinePolicy.daily(25));
        d.license("T", 1);
        var end = d.download("T", "A", LocalDate.EPOCH);
        assertThrows(IllegalStateException.class, () -> d.download("T", "B", LocalDate.EPOCH));
        check(d.download("T", "B", end).isAfter(end), "d.download(\"T\",\"B\",end).isAfter(end)");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void titleSearchAndCheckout() {
        var desk = new LibraryManagementSystem(7, 5, FinePolicy.daily(25));
        var member = new Member("Sam", 5);
        desk.add(ItemFactory.copy("04", new Book("Ocean Life", "Lee")));
        var byTitle = new SearchByTitleStrategy();
        check(desk.search(byTitle, "LIFE").size() == 1, "desk.search(byTitle,\"LIFE\").size()==1");
        desk.borrow("04", member.name(), LocalDate.EPOCH);
        check(
                desk.search(byTitle, "ocean").isEmpty()
                        && desk.state("04") instanceof CheckedOutState,
                "desk.search(byTitle,\"ocean\").isEmpty()&&desk.state(\"04\") instanceof"
                    + " CheckedOutState");
    }
}
