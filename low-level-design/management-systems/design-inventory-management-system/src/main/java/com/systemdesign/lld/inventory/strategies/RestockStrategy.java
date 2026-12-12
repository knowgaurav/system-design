package com.systemdesign.lld.inventory.strategies;

@FunctionalInterface
public interface RestockStrategy {
    boolean needed(int available);
}
