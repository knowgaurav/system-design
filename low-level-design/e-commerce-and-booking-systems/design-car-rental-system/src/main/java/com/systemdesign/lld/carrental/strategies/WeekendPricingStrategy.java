package com.systemdesign.lld.carrental.strategies;

import java.time.LocalDate;

public final class WeekendPricingStrategy implements PricingStrategy {
    public long quote(long rate, LocalDate start, LocalDate end, int busy, int total) {
        long price =
                start.datesUntil(end)
                        .mapToLong(
                                day -> day.getDayOfWeek().getValue() >= 6 ? rate + rate / 4 : rate)
                        .reduce(0L, Math::addExact);
        return busy * 2 >= total ? Math.addExact(price, price / 5) : price;
    }
}
