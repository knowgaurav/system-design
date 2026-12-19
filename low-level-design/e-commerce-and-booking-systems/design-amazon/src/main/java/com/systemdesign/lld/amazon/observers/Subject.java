package com.systemdesign.lld.amazon.observers;

@FunctionalInterface
public interface Subject {
    void observe(OrderObserver observer);
}
