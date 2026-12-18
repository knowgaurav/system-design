package com.systemdesign.lld.shoppingcart.observers;

import com.systemdesign.lld.shoppingcart.enums.CartStatus;

import java.util.Objects;
import java.util.function.Consumer;

public final class CartEventLogger implements CartObserver {
    private final Consumer<CartStatus> sink;

    public CartEventLogger(Consumer<CartStatus> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    public void onEvent(CartStatus event) {
        sink.accept(event);
    }
}
