package com.systemdesign.lld.splitwise;

import com.systemdesign.lld.splitwise.extensions.Transfer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** A positive balance is money owed to the member. All amounts are in cents. */
public final class BalanceSheet {
    private final Map<String, Long> balances = new TreeMap<>();

    public synchronized void split(String payer, long amount, List<String> members) {
        if (members.isEmpty() || amount <= 0 || Set.copyOf(members).size() != members.size()) {
            throw new IllegalArgumentException("Invalid split");
        }
        Map<String, Long> shares = new HashMap<>();
        for (int i = 0; i < members.size(); i++) {
            shares.put(
                    members.get(i),
                    amount / members.size() + (i < amount % members.size() ? 1 : 0));
        }
        expense(payer, shares);
    }

    public synchronized void expense(String payer, Map<String, Long> shares) {
        if (payer.isBlank()) {
            throw new IllegalArgumentException("Missing payer");
        }
        Map<String, Long> changes = new HashMap<>();
        long total = 0;
        for (var entry : shares.entrySet()) {
            if (entry.getKey().isBlank() || entry.getValue() < 0) {
                throw new IllegalArgumentException("Invalid share");
            }
            total = Math.addExact(total, entry.getValue());
            changes.put(entry.getKey(), -entry.getValue());
        }
        if (total == 0) {
            throw new IllegalArgumentException("Empty expense");
        }
        changes.merge(payer, total, Long::sum);
        changes.replaceAll((name, delta) -> Math.addExact(balance(name), delta));
        balances.putAll(changes);
    }

    public synchronized long balance(String user) {
        return balances.getOrDefault(user, 0L);
    }

    public synchronized void settle(Transfer transfer) {
        long amount = transfer.cents();
        if (amount <= 0 || balance(transfer.from()) > -amount || balance(transfer.to()) < amount) {
            throw new IllegalArgumentException("Invalid settlement");
        }
        balances.merge(transfer.from(), amount, Long::sum);
        balances.merge(transfer.to(), -amount, Long::sum);
    }

    /** Greedily pair each debtor with creditors in name order without mutating the ledger. */
    public synchronized List<Transfer> plan() {
        var copy = new TreeMap<>(balances);
        var creditors = new ArrayDeque<String>();
        copy.forEach(
                (name, value) -> {
                    if (value > 0) {
                        creditors.add(name);
                    }
                });
        var result = new ArrayList<Transfer>();
        for (String debtor : copy.keySet()) {
            long debt = copy.get(debtor);
            while (debt < 0) {
                String creditor = creditors.element();
                long credit = copy.get(creditor);
                long amount = debt <= -credit ? credit : -debt;
                result.add(new Transfer(debtor, creditor, amount));
                debt += amount;
                if (copy.merge(creditor, -amount, Long::sum) == 0) {
                    creditors.remove();
                }
            }
        }
        return List.copyOf(result);
    }

    public synchronized void convert(
            String payer, long foreign, BigDecimal rate, List<String> participants) {
        if (rate.signum() <= 0) {
            throw new IllegalArgumentException("Invalid rate");
        }
        split(
                payer,
                rate.multiply(BigDecimal.valueOf(foreign))
                        .setScale(0, RoundingMode.HALF_EVEN)
                        .longValueExact(),
                participants);
    }
}
