package com.systemdesign.lld.library;

public class LibraryTest {
    public static void main(String[] args) throws Exception {
        if (!LibraryTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var book = new Book("B", "Rivers", "Lee");
        var copy = new BookCopy("C", book);
        assert book.getAvailableCopyCount() == 1;
        copy.checkout(new Member("M", "Ari"));
        assert book.getAvailableCopyCount() == 0;
        copy.returnItem();
        assert copy.isAvailable();
        System.out.println("Passed — Copy availability during a loan");
    }
}
