package com.systemdesign.lld.moviebooking;

import java.util.*;

public class ShowtimeTest {
    public static void main(String[] args) throws Exception {
        if (!ShowtimeTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var seats = List.of(new Seat("A", 1, 1, SeatType.REGULAR), new Seat("B", 1, 2, SeatType.PREMIUM));
        var prices = Map.of(SeatType.REGULAR, 20.0, SeatType.PREMIUM, 30.0);
        assert new WeekdayPricingStrategy().calculatePrice(seats, prices) == 50;
        System.out.println("Passed — Seat category pricing");
    }
}
