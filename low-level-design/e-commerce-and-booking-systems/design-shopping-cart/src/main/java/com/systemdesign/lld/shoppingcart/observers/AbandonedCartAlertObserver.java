package com.systemdesign.lld.shoppingcart.observers;

import com.systemdesign.lld.shoppingcart.enums.CartStatus;

import java.util.function.Consumer;

public record AbandonedCartAlertObserver(Consumer<CartStatus> sink) implements CartObserver {
    public void onEvent(CartStatus status) {
        if (status == CartStatus.ABANDONED) {
            sink.accept(status);
        }
    }
}
