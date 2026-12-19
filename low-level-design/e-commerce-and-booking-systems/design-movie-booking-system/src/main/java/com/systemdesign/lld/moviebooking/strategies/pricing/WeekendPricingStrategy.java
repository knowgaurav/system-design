package com.systemdesign.lld.moviebooking;

import java.util.List;
import java.util.Map;

class WeekendPricingStrategy implements PricingStrategy {
    private static final double WEEKEND_SURCHARGE = 1.2;

    @Override
    public double calculatePrice(List<Seat> seats, Map<SeatType, Double> seatPrices) {
        double basePrice = seats.stream().mapToDouble(seat -> seatPrices.get(seat.getType())).sum();
        return basePrice * WEEKEND_SURCHARGE;
    }
}
