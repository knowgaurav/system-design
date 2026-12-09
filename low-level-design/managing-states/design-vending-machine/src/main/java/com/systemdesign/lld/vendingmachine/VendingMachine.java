package com.systemdesign.lld.vendingmachine;

import com.systemdesign.lld.vendingmachine.enums.Coin;
import com.systemdesign.lld.vendingmachine.extensions.CardPolicy;
import com.systemdesign.lld.vendingmachine.extensions.CoinDrawer;
import com.systemdesign.lld.vendingmachine.extensions.Purchase;
import com.systemdesign.lld.vendingmachine.extensions.SaleState;
import com.systemdesign.lld.vendingmachine.states.DispensingState;
import com.systemdesign.lld.vendingmachine.states.HasMoneyState;
import com.systemdesign.lld.vendingmachine.states.IdleState;
import com.systemdesign.lld.vendingmachine.states.ItemSelectedState;
import com.systemdesign.lld.vendingmachine.states.VendingMachineState;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.function.IntPredicate;

/** A selection reserves a slot for the current customer until sale or cancellation. */
public final class VendingMachine {
    private static final class Slot {
        final int price;
        int stock;

        Slot(int price, int stock) {
            this.price = price;
            this.stock = stock;
        }
    }

    private final Map<String, Slot> slots = new HashMap<>();
    private String selected;
    private int credit;

    public synchronized void stock(String item, int price, int quantity) {
        if (item.isBlank() || price < 1 || quantity < 1) {
            throw new IllegalArgumentException("Invalid product");
        }
        Slot slot = slots.computeIfAbsent(item, k -> new Slot(price, 0));
        if (slot.price != price) {
            throw new IllegalArgumentException("Price mismatch");
        }
        slot.stock = Math.addExact(slot.stock, quantity);
    }

    public synchronized int select(String item) {
        if (selected != null) {
            throw new IllegalStateException("Cancel previous selection first");
        }
        Slot slot = slots.get(item);
        if (slot == null || slot.stock == 0) {
            throw new IllegalStateException("Unavailable");
        }
        selected = item;
        return slot.price;
    }

    public synchronized void insert(int cents) {
        if (selected == null) {
            throw new IllegalStateException("Select an item first");
        }
        if (cents < 1) {
            throw new IllegalArgumentException("Invalid credit");
        }
        credit = Math.addExact(credit, cents);
    }

    public synchronized Purchase dispense() {
        Slot slot = slots.get(selected);
        if (!current().paid()) {
            throw new IllegalStateException("Payment incomplete");
        }
        slot.stock--;
        if (slot.stock <= threshold) {
            alerts.add(selected);
        }
        String item = selected;
        return new Purchase(item, cancel() - slot.price);
    }

    public synchronized int cancel() {
        int refund = credit;
        credit = 0;
        selected = null;
        return refund;
    }

    private final CoinDrawer drawer = new CoinDrawer();
    private int threshold;
    private CardPolicy policy = CardPolicy.ALLOW;

    public synchronized void cardPolicy(CardPolicy policy) {
        this.policy = Objects.requireNonNull(policy);
    }

    private final Queue<String> alerts = new ArrayDeque<>();

    public synchronized void threshold(int value) {
        if (value < 0) {
            throw new IllegalArgumentException();
        }
        threshold = value;
    }

    public synchronized List<String> drainAlerts() {
        var copy = List.copyOf(alerts);
        alerts.clear();
        return copy;
    }

    public synchronized void loadCoins(int value, int count) {
        drawer.add(value, count);
    }

    public synchronized Map<Integer, Integer> dispenseCoins() {
        Slot slot = slots.get(selected);
        if (slot == null || credit < slot.price) {
            throw new IllegalStateException("Payment incomplete");
        }
        var coins = drawer.take(credit - slot.price);
        dispense();
        return coins;
    }

    public synchronized Purchase payByCard(IntPredicate authorize) {
        if (selected == null || credit != 0) {
            throw new IllegalStateException("Select first and use a single payment method");
        }
        int price = slots.get(selected).price;
        if (!policy.permits(selected, price) || !authorize.test(price)) {
            throw new IllegalStateException("Declined");
        }
        credit = price;
        return dispense();
    }

    public synchronized SaleState state() {
        if (selected == null) {
            return SaleState.IDLE;
        }
        if (credit == 0) {
            return SaleState.SELECTED;
        }
        return credit >= slots.get(selected).price ? SaleState.READY : SaleState.FUNDED;
    }

    public synchronized void insert(Coin coin) {
        insert(coin.cents);
    }

    public synchronized VendingMachineState current() {
        return switch (state()) {
            case IDLE -> new IdleState();
            case SELECTED -> new ItemSelectedState();
            case FUNDED -> new HasMoneyState();
            case READY -> new DispensingState();
        };
    }
}
