package com.systemdesign.lld.parkinglot.extensions;

@FunctionalInterface
public interface Tariff {
    int hourly(int base, int occupied, int total);

    Tariff STANDARD = (base, used, total) -> base;
    Tariff SURGE =
            (base, used, total) -> used * 5L >= total * 4L ? Math.multiplyExact(base, 2) : base;
}
