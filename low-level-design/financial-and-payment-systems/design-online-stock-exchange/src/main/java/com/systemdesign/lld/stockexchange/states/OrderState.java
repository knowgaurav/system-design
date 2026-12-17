package com.systemdesign.lld.stockexchange.states;

public interface OrderState {
    String name();

    boolean allows(OrderState next);
}
