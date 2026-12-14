package com.systemdesign.lld.learning.observers;

@FunctionalInterface
public interface ProgressObserver {
    void completed(String student, String course);
}
