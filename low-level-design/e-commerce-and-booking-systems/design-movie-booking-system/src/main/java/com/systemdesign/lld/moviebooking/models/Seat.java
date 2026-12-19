package com.systemdesign.lld.moviebooking.models;

import com.systemdesign.lld.moviebooking.enums.SeatType;

public record Seat(String row, int column, SeatType type) {
    public String code() {
        return row + column;
    }
}
