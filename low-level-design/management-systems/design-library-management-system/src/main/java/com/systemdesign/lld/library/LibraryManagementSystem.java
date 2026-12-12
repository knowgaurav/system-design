package com.systemdesign.lld.library;

import com.systemdesign.lld.library.entities.BookCopy;
import com.systemdesign.lld.library.entities.Loan;
import com.systemdesign.lld.library.extensions.FinePolicy;
import com.systemdesign.lld.library.services.TransactionService;
import com.systemdesign.lld.library.states.AvailableState;
import com.systemdesign.lld.library.states.CheckedOutState;
import com.systemdesign.lld.library.states.ItemState;
import com.systemdesign.lld.library.states.OnHoldState;
import com.systemdesign.lld.library.strategy.SearchStrategy;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LibraryManagementSystem {
    private final TransactionService catalog;
    private final FinePolicy fines;
    private final int days;
    private final Map<String, Deque<String>> queues = new HashMap<>();
    private final Map<String, Set<String>> authors = new HashMap<>();
    private final Map<String, Integer> licenses = new HashMap<>();
    private final Map<String, Map<String, LocalDate>> digital = new HashMap<>();

    public LibraryManagementSystem(int days, int limit, FinePolicy fines) {
        catalog = new TransactionService(days, limit);
        this.days = days;
        this.fines = fines;
    }

    public synchronized void add(BookCopy book) {
        catalog.add(book);
    }

    public synchronized void hold(String code, String member) {
        if (member.isBlank()) {
            throw new IllegalArgumentException();
        }
        var q = queues.computeIfAbsent(code, k -> new ArrayDeque<>());
        if (!q.contains(member)) {
            q.add(member);
        }
    }

    public synchronized Loan borrow(String code, String member, LocalDate date) {
        var queue = queues.get(code);
        if (queue != null && !queue.isEmpty() && !queue.element().equals(member)) {
            throw new IllegalStateException("Reserved");
        }
        Loan loan = catalog.borrow(code, member, date);
        if (queue != null) {
            queue.poll();
        }
        authors.computeIfAbsent(member, k -> new HashSet<>()).add(loan.copy().author());
        return loan;
    }

    public synchronized long checkIn(String code, LocalDate date) {
        return fines.charge(catalog.checkIn(code, date));
    }

    public synchronized List<BookCopy> recommend(String member) {
        return catalog.available("").stream()
                .filter(b -> authors.getOrDefault(member, Set.of()).contains(b.author()))
                .filter(
                        b ->
                                !queues.containsKey(b.barcode())
                                        || queues.get(b.barcode()).isEmpty()
                                        || member.equals(queues.get(b.barcode()).peek()))
                .toList();
    }

    public synchronized void license(String title, int count) {
        if (count < 1) {
            throw new IllegalArgumentException();
        }
        licenses.put(title, count);
    }

    public synchronized LocalDate download(String title, String member, LocalDate now) {
        var loans = digital.computeIfAbsent(title, k -> new HashMap<>());
        loans.values().removeIf(d -> !d.isAfter(now));
        if (!loans.containsKey(member) && loans.size() >= licenses.getOrDefault(title, 0)) {
            throw new IllegalStateException("License limit");
        }
        return loans.computeIfAbsent(member, k -> now.plusDays(days));
    }

    public synchronized List<BookCopy> search(SearchStrategy by, String query) {
        return catalog.available("").stream().filter(b -> by.matches(b, query)).toList();
    }

    public synchronized ItemState state(String code) {
        if (catalog.available("").stream().noneMatch(b -> b.barcode().equals(code))) {
            return new CheckedOutState();
        }
        return queues.containsKey(code) && !queues.get(code).isEmpty()
                ? new OnHoldState()
                : new AvailableState();
    }
}
