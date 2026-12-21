package com.systemdesign.lld.fooddelivery.observer;

import com.systemdesign.lld.fooddelivery.models.Address;

@FunctionalInterface
public interface OrderObserver {
    void location(long id, Address address);
}
