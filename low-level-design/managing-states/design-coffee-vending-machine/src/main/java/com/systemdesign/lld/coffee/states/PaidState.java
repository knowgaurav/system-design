package com.systemdesign.lld.coffee;

class PaidState implements VendingMachineState {
    @Override
    public void selectCoffee(CoffeeVendingMachine m, Coffee c) {
        System.out.println("Already paid. Please dispense or cancel.");
    }

    @Override
    public void insertMoney(CoffeeVendingMachine machine, int amount) {
        machine.setMoneyInserted(machine.getMoneyInserted() + amount);
        System.out.println("Additional " + amount + " inserted. Total: " + machine.getMoneyInserted());
    }

    @Override
    public void dispenseCoffee(CoffeeVendingMachine machine) {
        Inventory inventory = Inventory.getInstance();
        Coffee coffee = machine.getSelectedCoffee();

        if (!inventory.hasIngredients(coffee.getRecipe())) {
            System.out.println("Sorry, we ran out of ingredients. Refunding " + machine.getMoneyInserted());
            machine.reset();
            machine.setState(new ReadyState());
            return;
        }

        inventory.deductIngredients(coffee.getRecipe());
        coffee.prepare();

        int change = machine.getMoneyInserted() - coffee.getPrice();
        if (change > 0) {
            System.out.println("Here's your change: " + change);
        }

        machine.reset();
        machine.setState(new ReadyState());
    }

    @Override
    public void cancel(CoffeeVendingMachine machine) {
        System.out.println("Transaction cancelled. Refunding " + machine.getMoneyInserted());
        machine.reset();
        machine.setState(new ReadyState());
    }
}
