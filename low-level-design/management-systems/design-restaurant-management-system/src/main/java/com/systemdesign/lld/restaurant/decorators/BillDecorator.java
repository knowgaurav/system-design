package com.systemdesign.lld.restaurant.decorators;

import com.systemdesign.lld.restaurant.models.BillComponent;

public abstract class BillDecorator implements BillComponent {
    private final BillComponent base;

    protected BillDecorator(BillComponent bill) {
        base = bill;
    }

    protected abstract int percent();

    public long total() {
        long subtotal = base.total();
        return Math.addExact(subtotal, Math.multiplyExact(subtotal, percent()) / 100);
    }
}
