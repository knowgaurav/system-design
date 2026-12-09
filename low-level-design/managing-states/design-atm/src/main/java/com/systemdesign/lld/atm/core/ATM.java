package com.systemdesign.lld.atm.core;

import com.systemdesign.lld.atm.enums.ATMState;
import com.systemdesign.lld.atm.enums.TransactionType;
import com.systemdesign.lld.atm.exceptions.ATMException;
import com.systemdesign.lld.atm.extensions.AccountProvider;
import com.systemdesign.lld.atm.extensions.WithdrawalPolicy;
import com.systemdesign.lld.atm.handlers.CashHandler;
import com.systemdesign.lld.atm.models.Card;
import com.systemdesign.lld.atm.models.Transaction;
import com.systemdesign.lld.atm.states.ATMStateHandler;
import com.systemdesign.lld.atm.states.AuthenticatedState;
import com.systemdesign.lld.atm.states.CardInsertedState;
import com.systemdesign.lld.atm.states.IdleState;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** One active session. The dispenser holds notes of one denomination. */
public final class ATM {
    private final AccountProvider bank;
    private final int denomination;
    private int notes;
    private String card;
    private AccountProvider.Account account;
    private int attempts;
    private WithdrawalPolicy policy = (amount, balance) -> true;

    public synchronized void policy(WithdrawalPolicy policy) {
        if (card != null) {
            throw new IllegalStateException("Active session");
        }
        this.policy = Objects.requireNonNull(policy);
    }

    public ATM(AccountProvider bank, int denomination, int notes) {
        if (denomination <= 0 || notes < 0) {
            throw new IllegalArgumentException("Invalid cassette");
        }
        this.bank = Objects.requireNonNull(bank);
        this.denomination = denomination;
        this.notes = notes;
    }

    public synchronized void insert(String number) {
        if (card != null) {
            throw new IllegalStateException("Card already inserted");
        }
        if (number.isBlank()) {
            throw new IllegalArgumentException("Missing card");
        }
        card = number;
    }

    public synchronized boolean verify(String pin) {
        if (state() != ATMState.AWAITING_PIN) {
            throw new IllegalStateException("Insert a card first");
        }
        account = bank.authenticate(card, pin);
        if (account == null && ++attempts == 3) {
            eject();
        }
        return account != null;
    }

    private AccountProvider.Account session() {
        if (account == null) {
            throw new IllegalStateException("Authentication required");
        }
        return account;
    }

    public synchronized long balance() {
        return session().balance();
    }

    public synchronized int withdraw(int amount) {
        var current = session();
        if (amount <= 0 || amount % denomination != 0) {
            throw new IllegalArgumentException("Unsupported amount");
        }
        int count = amount / denomination;
        if (count > notes || !policy.permits(amount, current.balance()) || !current.debit(amount)) {
            throw new IllegalStateException("Insufficient cash or funds");
        }
        notes -= count;
        return count;
    }

    public synchronized void deposit(int count) {
        var current = session();
        if (count < 1) {
            throw new IllegalArgumentException("Invalid note count");
        }
        int total = Math.addExact(notes, count);
        current.credit(Math.multiplyExact(count, denomination));
        notes = total;
    }

    public synchronized void eject() {
        card = null;
        account = null;
        attempts = 0;
    }

    public synchronized void depositCheck(String reference, int amount) {
        if (!(session() instanceof BankService.Ledger ledger)) {
            throw new IllegalStateException("Check processing unavailable");
        }
        ledger.submit(reference, amount);
    }

    public synchronized int fastCash(int amount) {
        if (!Set.of(100, 200, 500).contains(amount)) {
            throw new IllegalArgumentException("Unknown preset");
        }
        return withdraw(amount);
    }

    public synchronized ATMState state() {
        if (card == null) {
            return ATMState.IDLE;
        }
        return account == null ? ATMState.AWAITING_PIN : ATMState.AUTHENTICATED;
    }

    public synchronized Map<Integer, Integer> withdraw(int amount, CashDispenser cassette) {
        AccountProvider.Account owner = session();
        if (!policy.permits(amount, owner.balance())) {
            throw new IllegalStateException();
        }
        return cassette.dispense(amount, owner::debit);
    }

    public synchronized ATMStateHandler handler() {
        return switch (state()) {
            case IDLE -> new IdleState();
            case AWAITING_PIN -> new CardInsertedState();
            case AUTHENTICATED -> new AuthenticatedState();
        };
    }

    public synchronized Transaction withdraw(Card owner, int amount, CashHandler cash) {
        if (!owner.number().equals(card)
                || !handler().permits(TransactionType.WITHDRAW)
                || !policy.permits(amount, balance())) {
            throw new ATMException("Not authorized");
        }
        cash.withdraw(amount, session()::debit);
        return new Transaction(TransactionType.WITHDRAW, amount, balance());
    }
}
