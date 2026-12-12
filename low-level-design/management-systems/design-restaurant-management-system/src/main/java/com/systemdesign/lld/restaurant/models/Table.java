package com.systemdesign.lld.restaurant.models;

import com.systemdesign.lld.restaurant.enums.TableStatus;

public record Table(int number, int capacity, TableStatus status) {
    public boolean fits(int guests) {
        return status == TableStatus.FREE && capacity >= guests;
    }
}
