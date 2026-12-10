package com.systemdesign.lld.coffee;

import java.util.Map;

abstract class CoffeeDecorator extends Coffee {
    protected Coffee decoratedCoffee;

    public CoffeeDecorator(Coffee coffee) {
        this.decoratedCoffee = coffee;
    }

    @Override
    public String getCoffeeType() {
        return decoratedCoffee.getCoffeeType();
    }

    @Override
    public int getPrice() {
        return decoratedCoffee.getPrice();
    }

    @Override
    public Map<Ingredient, Integer> getRecipe() {
        return decoratedCoffee.getRecipe();
    }

    @Override
    protected void addCondiments() {

    }

    @Override
    public void prepare() {
        decoratedCoffee.prepare();
    }
}
