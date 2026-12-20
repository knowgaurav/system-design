package com.systemdesign.lld.carrental.observers;

import com.systemdesign.lld.carrental.models.Bill;

import java.util.Objects;
import java.util.function.Consumer;

public final class InvoiceObserver implements RentalObserver {
    private final Consumer<Bill> sink;

    public InvoiceObserver(Consumer<Bill> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    public void onEvent(Bill event) {
        sink.accept(event);
    }
}
