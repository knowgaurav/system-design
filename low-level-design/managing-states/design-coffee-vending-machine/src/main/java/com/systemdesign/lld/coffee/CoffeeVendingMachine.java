package com.systemdesign.lld.coffee;

import com.systemdesign.lld.coffee.extensions.Drink;
import com.systemdesign.lld.coffee.extensions.MachineState;
import com.systemdesign.lld.coffee.extensions.Pricing;
import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.states.PaidState;
import com.systemdesign.lld.coffee.states.ReadyState;
import com.systemdesign.lld.coffee.states.SelectingState;
import com.systemdesign.lld.coffee.states.VendingMachineState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.IntPredicate;

/** Choose a named recipe, verify payment and consume all required ingredients in one operation. */
public final class CoffeeVendingMachine {
    private final Map<String, Integer> stock = new HashMap<>();
    private final Map<String, Recipe> menu = new HashMap<>();

    public synchronized void add(Recipe recipe) {
        menu.put(recipe.name(), recipe);
    }

    public synchronized void refill(String ingredient, int units) {
        if (units <= 0) {
            throw new IllegalArgumentException("Invalid refill");
        }
        stock.merge(ingredient, units, Math::addExact);
    }

    public synchronized int remaining(String ingredient) {
        return stock.getOrDefault(ingredient, 0);
    }

    /** Check every ingredient before touching stock. Returns change in cents. */
    public synchronized int brew(String name, int paid) {
        return prepare(menu.get(name), paid, null);
    }

    private int prepare(Recipe recipe, int paid, IntPredicate authorize) {
        transition(new SelectingState());
        try {
            if (state == MachineState.MAINTENANCE) {
                throw new IllegalStateException("Maintenance");
            }
            if (recipe == null || paid < recipe.price()) {
                throw new IllegalArgumentException("Unknown drink or insufficient payment");
            }
            recipe.ingredients()
                    .forEach(
                            (ingredient, units) -> {
                                if (remaining(ingredient) < units) {
                                    throw new IllegalStateException("Missing " + ingredient);
                                }
                            });
            if (authorize != null && !authorize.test(recipe.price())) {
                throw new IllegalStateException("Payment declined");
            }
            transition(new PaidState());
            recipe.ingredients()
                    .forEach((ingredient, units) -> stock.merge(ingredient, -units, Integer::sum));
            return paid - recipe.price();
        } finally {
            transition(new ReadyState());
        }
    }

    private final Map<String, Integer> thresholds = new TreeMap<>();
    private MachineState state = MachineState.READY;
    private Pricing pricing = Pricing.STANDARD;

    public synchronized void pricing(Pricing pricing) {
        this.pricing = Objects.requireNonNull(pricing);
    }

    public synchronized void maintenance(boolean enabled) {
        state = enabled ? MachineState.MAINTENANCE : MachineState.READY;
    }

    public synchronized void monitor(String ingredient, int threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException();
        }
        thresholds.put(ingredient, threshold);
    }

    public synchronized List<String> alerts() {
        return thresholds.keySet().stream().filter(i -> remaining(i) <= thresholds.get(i)).toList();
    }

    public synchronized int payByCard(String name, List<Recipe> extras, IntPredicate authorize) {
        var order = menu.get(name);
        if (order == null) {
            throw new IllegalArgumentException("Unknown drink");
        }
        for (Recipe topping : extras) {
            order = Drink.add(order, topping);
        }
        order = new Recipe(order.name(), pricing.price(order), order.ingredients());
        prepare(order, order.price(), Objects.requireNonNull(authorize));
        return order.price();
    }

    private VendingMachineState phase = new ReadyState();

    private void transition(VendingMachineState next) {
        if (!phase.allows(next)) {
            throw new IllegalStateException("Machine busy");
        }
        phase = next;
    }

    public synchronized VendingMachineState phase() {
        return phase;
    }
}
