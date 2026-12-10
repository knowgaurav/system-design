package com.systemdesign.lld.coffee;

import com.systemdesign.lld.coffee.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.coffee.enums.CoffeeType;
import com.systemdesign.lld.coffee.enums.Ingredient;
import com.systemdesign.lld.coffee.enums.ToppingType;
import com.systemdesign.lld.coffee.extensions.Recipe;
import com.systemdesign.lld.coffee.factory.CoffeeFactory;
import com.systemdesign.lld.coffee.singleton.Inventory;
import com.systemdesign.lld.coffee.states.ReadyState;
import com.systemdesign.lld.coffee.states.SelectingState;

import java.util.List;
import java.util.Map;

public final class CoffeeMachineTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("atomicBrew", CoffeeMachineTest::atomicBrew);
        run("badRecipe", CoffeeMachineTest::badRecipe);
        run("sharedIngredients", CoffeeMachineTest::sharedIngredients);
        run("maintenanceAndAuthorization", CoffeeMachineTest::maintenanceAndAuthorization);
        run("extraShot", CoffeeMachineTest::extraShot);
        run("stockRace", ConcurrencyDemo::stockRace);
        run("decoratedDrinkConsumesStock", CoffeeMachineTest::decoratedDrinkConsumesStock);
        run("reentrantPayment", CoffeeMachineTest::reentrantPayment);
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

    private static void atomicBrew() {
        var machine = new CoffeeVendingMachine();
        machine.add(new Recipe("Latte", 250, Map.of("milk", 10, "beans", 2)));
        machine.refill("milk", 20);
        assertThrows(IllegalStateException.class, () -> machine.brew("Latte", 300));
        if (!(machine.remaining("milk") == 20)) {
            throw new AssertionError("machine.remaining(\"milk\")==20");
        }
        machine.refill("beans", 2);
        assertThrows(IllegalArgumentException.class, () -> machine.brew("Latte", 200));
        if (!(machine.brew("Latte", 300) == 50)) {
            throw new AssertionError("machine.brew(\"Latte\",300)==50");
        }
        if (!(machine.remaining("beans") == 0 && machine.remaining("milk") == 10)) {
            throw new AssertionError(
                    "machine.remaining(\"beans\")==0&&machine.remaining(\"milk\")==10");
        }
    }

    private static void badRecipe() {
        assertThrows(
                IllegalArgumentException.class, () -> new Recipe("Tea", 100, Map.of("water", 0)));
    }

    private static void sharedIngredients() {
        var machine = new CoffeeVendingMachine();
        machine.add(new Recipe("Single", 100, Map.of("beans", 1)));
        machine.add(new Recipe("Double", 150, Map.of("beans", 2)));
        machine.refill("beans", 2);
        machine.brew("Single", 100);
        assertThrows(IllegalStateException.class, () -> machine.brew("Double", 150));
        if (!(machine.remaining("beans") == 1)) {
            throw new AssertionError("machine.remaining(\"beans\")==1");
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

    private static void maintenanceAndAuthorization() {
        var m = new CoffeeVendingMachine();
        m.add(new Recipe("Tea", 2, Map.of("leaf", 1)));
        m.refill("leaf", 1);
        m.maintenance(true);
        assertThrows(IllegalStateException.class, () -> m.brew("Tea", 2));
        m.maintenance(false);
        assertThrows(IllegalStateException.class, () -> m.payByCard("Tea", List.of(), p -> false));
        check(m.remaining("leaf") == 1, "m.remaining(\"leaf\")==1");
    }

    private static void extraShot() {
        var m = new CoffeeVendingMachine();
        var shot = new Recipe("Shot", 100, Map.of("beans", 2));
        m.add(shot);
        m.refill("beans", 5);
        m.monitor("beans", 1);
        check(
                m.payByCard("Shot", List.of(shot), p -> p == 200) == 200
                        && m.alerts().contains("beans"),
                "m.payByCard(\"Shot\",List.of(shot),p->p==200)==200&&m.alerts().contains(\"beans\")");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void decoratedDrinkConsumesStock() {
        var machine = new CoffeeVendingMachine();
        var inventory = Inventory.instance();
        inventory.supply(machine, Ingredient.BEANS, 8);
        inventory.supply(machine, Ingredient.WATER, 30);
        inventory.supply(machine, Ingredient.SUGAR, 2);
        var cup = CoffeeFactory.create(CoffeeType.ESPRESSO, ToppingType.EXTRA_SUGAR);
        check(cup.prepare(machine, 150) == 20, "cup.prepare(machine,150)==20");
        check(
                machine.remaining("sugar") == 1 && machine.remaining("beans") == 0,
                "machine.remaining(\"sugar\")==1&&machine.remaining(\"beans\")==0");
    }

    private static void reentrantPayment() {
        var machine = new CoffeeVendingMachine();
        var cup = CoffeeFactory.espresso();
        machine.add(cup);
        machine.refill("beans", 8);
        machine.refill("water", 30);
        var price =
                machine.payByCard(
                        cup.name(),
                        List.of(),
                        amount -> {
                            check(
                                    machine.phase() instanceof SelectingState,
                                    "machine.phase() instanceof SelectingState");
                            assertThrows(
                                    IllegalStateException.class,
                                    () -> machine.brew(cup.name(), amount));
                            return true;
                        });
        check(
                price == cup.price()
                        && machine.phase() instanceof ReadyState
                        && machine.remaining("beans") == 0,
                "price==cup.price()&&machine.phase() instanceof"
                    + " ReadyState&&machine.remaining(\"beans\")==0");
    }
}
