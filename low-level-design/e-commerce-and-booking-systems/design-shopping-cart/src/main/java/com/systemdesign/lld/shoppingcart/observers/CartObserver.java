package com.systemdesign.lld.shoppingcart.observers;

import com.systemdesign.lld.shoppingcart.enums.CartStatus;

@FunctionalInterface
public interface CartObserver {
    void onEvent(CartStatus event);
}
