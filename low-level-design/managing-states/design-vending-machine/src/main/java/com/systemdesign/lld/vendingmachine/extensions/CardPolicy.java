package com.systemdesign.lld.vendingmachine.extensions;

@FunctionalInterface
public interface CardPolicy {
    boolean permits(String product, int cents);

    CardPolicy ALLOW = (product, cents) -> true;

    static CardPolicy ceiling(int max) {
        return (product, cents) -> cents <= max;
    }
}
