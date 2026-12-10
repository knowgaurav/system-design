package com.systemdesign.lld.coffee;

import java.util.List;

public class CoffeeVendingMachineDemo {
    public static void main(String[] args) {
        CoffeeVendingMachine machine = CoffeeVendingMachine.getInstance();

        System.out.println("=== Initializing Vending Machine (admin restock) ===");
        machine.refill(Ingredient.COFFEE_BEANS, 50);
        machine.refill(Ingredient.WATER, 500);
        machine.refill(Ingredient.MILK, 200);
        machine.refill(Ingredient.SUGAR, 100);
        machine.refill(Ingredient.CARAMEL_SYRUP, 50);
        machine.printInventory();

        System.out.println("\n--- SCENARIO 1: Buy a Latte (Success) ---");
        machine.selectCoffee(CoffeeType.LATTE, List.of());
        machine.insertMoney(200);
        machine.insertMoney(50);
        machine.dispenseCoffee();
        machine.printInventory();

        System.out.println("\n--- SCENARIO 2: Buy Espresso (Insufficient Funds & Cancel) ---");
        machine.selectCoffee(CoffeeType.ESPRESSO, List.of());
        machine.insertMoney(100);
        machine.dispenseCoffee();
        machine.cancel();
        machine.printInventory();

        System.out.println("\n--- SCENARIO 3: Buy Cappuccino (Out of Milk) ---");
        machine.selectCoffee(CoffeeType.CAPPUCCINO, List.of(ToppingType.CARAMEL_SYRUP, ToppingType.EXTRA_SUGAR));

        System.out.println("\n--- SCENARIO 4: Admin Refills Milk, Retry (Success) ---");
        machine.refill(Ingredient.MILK, 200);
        machine.printInventory();
        machine.selectCoffee(CoffeeType.LATTE, List.of(ToppingType.CARAMEL_SYRUP));
        machine.insertMoney(250);
        machine.dispenseCoffee();
        machine.printInventory();

        System.out.println("\n--- SCENARIO 5: Admin Reset ---");
        machine.selectCoffee(CoffeeType.ESPRESSO, List.of());
        machine.resetMachine();
        machine.dispenseCoffee();
    }
}
