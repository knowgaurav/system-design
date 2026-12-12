package com.systemdesign.lld.inventory.extensions;

@FunctionalInterface
public interface Sourcing {
    int cost(String warehouse, int available);

    Sourcing MOST_STOCK = (name, count) -> -count;
}
