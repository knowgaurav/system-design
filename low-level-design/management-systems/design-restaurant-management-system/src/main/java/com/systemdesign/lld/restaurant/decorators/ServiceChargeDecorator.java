package com.systemdesign.lld.restaurant.decorators;

import com.systemdesign.lld.restaurant.models.BillComponent;

public final class ServiceChargeDecorator extends BillDecorator {
    public ServiceChargeDecorator(BillComponent bill) {
        super(bill);
    }

    protected int percent() {
        return 10;
    }
}
