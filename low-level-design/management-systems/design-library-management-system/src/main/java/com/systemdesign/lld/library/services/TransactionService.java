package com.systemdesign.lld.library.services;

import com.systemdesign.lld.library.entities.BookCopy;
import com.systemdesign.lld.library.entities.Loan;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Find available copies by title or author, issue loans and calculate overdue days on return. */
public final class TransactionService {
    private final Map<String, BookCopy> catalog = new TreeMap<>();
    private final Map<String, Loan> loans = new HashMap<>();
    private final int days, limit;

    public TransactionService(int days, int limit) {
        if (days < 1 || limit < 1) {
            throw new IllegalArgumentException("Invalid lending policy");
        }
        this.days = days;
        this.limit = limit;
    }

    public synchronized void add(BookCopy book) {
        if (book.barcode().isBlank()
                || book.title().isBlank()
                || book.author().isBlank()
                || catalog.putIfAbsent(book.barcode(), book) != null) {
            throw new IllegalArgumentException("Invalid copy");
        }
    }

    public synchronized List<BookCopy> available(String query) {
        String term = query.toLowerCase(Locale.ROOT);
        return catalog.values().stream()
                .filter(b -> !loans.containsKey(b.barcode()))
                .filter(
                        b ->
                                b.title().toLowerCase(Locale.ROOT).contains(term)
                                        || b.author().toLowerCase(Locale.ROOT).contains(term))
                .toList();
    }

    public synchronized Loan borrow(String barcode, String member, LocalDate date) {
        var book = catalog.get(barcode);
        if (book == null || member.isBlank()) {
            throw new IllegalArgumentException("Invalid borrower or copy");
        }
        if (loans.containsKey(barcode)
                || loans.values().stream().filter(l -> l.member().equals(member)).count()
                        >= limit) {
            throw new IllegalStateException("Cannot issue copy");
        }
        var loan = new Loan(book, member, date, date.plusDays(days));
        loans.put(barcode, loan);
        return loan;
    }

    /** Returns the number of days overdue. */
    public synchronized long checkIn(String barcode, LocalDate date) {
        Loan loan = loans.get(barcode);
        if (loan == null || date.isBefore(loan.borrowed())) {
            throw new IllegalArgumentException("Invalid return");
        }
        loans.remove(barcode);
        return Math.max(0, ChronoUnit.DAYS.between(loan.due(), date));
    }
}
