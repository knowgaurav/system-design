package com.systemdesign.lld.amazon.states;

public interface OrderState {
    String name();

    boolean allows(OrderState next);
}
