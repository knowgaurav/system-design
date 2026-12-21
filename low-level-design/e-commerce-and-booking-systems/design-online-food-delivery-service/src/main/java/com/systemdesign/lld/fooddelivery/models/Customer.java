package com.systemdesign.lld.fooddelivery.models;

public record Customer(String name, Address address) implements User {}
