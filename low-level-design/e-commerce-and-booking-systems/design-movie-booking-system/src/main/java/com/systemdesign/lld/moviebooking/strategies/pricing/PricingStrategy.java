package com.systemdesign.lld.moviebooking;

import java.util.List;
import java.util.Map;

interface PricingStrategy {
    double calculatePrice(List<Seat> seats, Map<SeatType, Double> seatPrices);
}
