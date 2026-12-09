package com.systemdesign.lld.atm.core;

import com.systemdesign.lld.atm.extensions.AccountProvider;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

public final class BankService implements AccountProvider {
    private final Map<String, Ledger> accounts = new HashMap<>();
    private final Map<String, Integer> failures = new HashMap<>();
    private final BiFunction<String, String, Boolean> verify;

    public BankService(BiFunction<String, String, Boolean> verify) {
        this.verify = verify;
    }

    public synchronized Ledger open(String card, int funds) {
        if (funds < 0 || accounts.containsKey(card)) {
            throw new IllegalArgumentException("Invalid account");
        }
        Ledger ledger = new Ledger(funds);
        accounts.put(card, ledger);
        return ledger;
    }

    public synchronized boolean blocked(String card) {
        return failures.getOrDefault(card, 0) >= 3;
    }

    public synchronized Ledger authenticate(String card, String pin) {
        if (blocked(card) || !accounts.containsKey(card)) {
            return null;
        }
        if (!verify.apply(card, pin)) {
            failures.merge(card, 1, Integer::sum);
            return null;
        }
        failures.remove(card);
        return accounts.get(card);
    }

    public static final class Ledger implements com.systemdesign.lld.atm.models.Account {
        private long funds;
        private final Map<String, Integer> checks = new HashMap<>();

        private Ledger(int funds) {
            this.funds = funds;
        }

        public synchronized long balance() {
            return funds;
        }

        public synchronized boolean debit(int amount) {
            if (amount <= 0 || amount > funds) {
                return false;
            }
            funds -= amount;
            return true;
        }

        public synchronized void credit(int amount) {
            if (amount <= 0) {
                throw new IllegalArgumentException();
            }
            funds = Math.addExact(funds, amount);
        }

        public synchronized void submit(String reference, int amount) {
            if (reference.isBlank()
                    || amount <= 0
                    || checks.putIfAbsent(reference, amount) != null) {
                throw new IllegalArgumentException("Invalid check");
            }
        }

        public synchronized void clear(String reference) {
            int amount = checks.getOrDefault(reference, 0);
            if (amount == 0) {
                throw new IllegalStateException("No pending check");
            }
            credit(amount);
            checks.put(reference, 0);
        }
    }
}
