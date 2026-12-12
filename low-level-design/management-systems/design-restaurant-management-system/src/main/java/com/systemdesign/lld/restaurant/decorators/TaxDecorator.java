package com.systemdesign.lld.restaurant.decorators;

import com.systemdesign.lld.restaurant.models.BillComponent;

public final class TaxDecorator extends BillDecorator {
    public TaxDecorator(BillComponent bill) {
        super(bill);
    }

    protected int percent() {
        return 5;
    }
}
