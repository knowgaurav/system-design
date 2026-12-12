package com.systemdesign.lld.restaurant.models;

public record BaseBill(Bill bill) implements BillComponent {
    public long total() {
        return bill.total();
    }
}
