package com.systemdesign.lld.carrental.models;

import java.time.LocalDate;

public record Reservation(
        long id, String car, String driver, LocalDate start, LocalDate end, long price) {
    public boolean overlaps(LocalDate from, LocalDate until) {
        return start.isBefore(until) && from.isBefore(end);
    }
}
