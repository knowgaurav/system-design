package com.systemdesign.lld.moviebooking;

import java.util.List;
import java.util.Map;

class WeekdayPricingStrategy implements PricingStrategy {
    @Override
    public double calculatePrice(List<Seat> seats, Map<SeatType, Double> seatPrices) {
        return seats.stream().mapToDouble(seat -> seatPrices.get(seat.getType())).sum();
    }
}
