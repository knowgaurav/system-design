package com.systemdesign.lld.moviebooking;

import com.systemdesign.lld.moviebooking.models.Screen;
import com.systemdesign.lld.moviebooking.models.Show;
import com.systemdesign.lld.moviebooking.strategies.pricing.WeekendPricingStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

public final class MovieBookingDemo {
    public static void main(String[] args) throws Exception {
        var manager =
                new BookingManager(
                        new Show(
                                new Screen(List.of("A", "B"), 4),
                                Instant.EPOCH.plusSeconds(9000),
                                200),
                        Duration.ofMinutes(5),
                        new WeekendPricingStrategy());
        var hold = manager.reserve("Sam", 3, Instant.EPOCH).orElseThrow();
        System.out.println("Group seats = " + new TreeSet<>(hold.seats()));
    }
}
