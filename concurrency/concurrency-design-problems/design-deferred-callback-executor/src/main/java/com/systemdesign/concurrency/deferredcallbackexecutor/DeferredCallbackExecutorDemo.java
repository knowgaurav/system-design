package com.systemdesign.concurrency.deferredcallbackexecutor;

public final class DeferredCallbackExecutorDemo {
    public static void main(String[] args) throws Exception {
        try (var timer = new DeferredCallbackExecutor()) {
            var later = timer.schedule(() -> System.out.println("late"), 60_000);
            timer.schedule(() -> System.out.println("first"), 0).await();
            System.out.println("Cancelled pending = " + later.cancel());
        }
    }
}
