package com.systemdesign.lld.coffee;

public class CoffeeMachineTest {
    public static void main(String[] args) throws Exception {
        if (!CoffeeMachineTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var espresso = new Espresso();
        assert espresso.getPrice() == 150;
        assert espresso.getRecipe().get(Ingredient.COFFEE_BEANS) == 7;
        assert espresso.getRecipe().get(Ingredient.WATER) == 30;
        System.out.println("Passed — Espresso recipe and price");
    }
}
