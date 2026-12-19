package com.systemdesign.lld.amazon.observers;

import com.systemdesign.lld.amazon.models.Order;

@FunctionalInterface
public interface OrderObserver {
    void onEvent(Order event);
}
