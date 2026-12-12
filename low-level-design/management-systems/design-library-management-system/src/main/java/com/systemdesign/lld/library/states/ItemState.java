package com.systemdesign.lld.library.states;

public interface ItemState {
    String name();

    boolean allows(ItemState next);
}
