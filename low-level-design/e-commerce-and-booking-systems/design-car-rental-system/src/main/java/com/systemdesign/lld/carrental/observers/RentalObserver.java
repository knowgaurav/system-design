package com.systemdesign.lld.carrental.observers;

import com.systemdesign.lld.carrental.models.Bill;

@FunctionalInterface
public interface RentalObserver {
    void onEvent(Bill event);
}
