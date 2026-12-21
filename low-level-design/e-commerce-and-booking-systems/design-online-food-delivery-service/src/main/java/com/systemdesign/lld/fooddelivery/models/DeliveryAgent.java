package com.systemdesign.lld.fooddelivery.models;

public record DeliveryAgent(String name, Address location) implements User {}
