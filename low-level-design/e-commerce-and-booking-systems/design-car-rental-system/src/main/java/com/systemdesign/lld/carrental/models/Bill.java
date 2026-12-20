package com.systemdesign.lld.carrental.models;

import com.systemdesign.lld.carrental.enums.PaymentMethod;
import com.systemdesign.lld.carrental.exceptions.CarRentalException;

import java.util.List;
import java.util.Objects;

public record Bill(long rental, long damage) {
    public long total() {
        return Math.addExact(rental, damage);
    }

    public long total(List<Equipment> items, int days, PaymentMethod payment) {
        Objects.requireNonNull(payment);
        if (days < 1) {
            throw new CarRentalException("Invalid duration");
        }
        long price = total();
        for (var item : items) {
            price = Math.addExact(price, Math.multiplyExact((long) item.daily(), days));
        }
        return price;
    }
}
