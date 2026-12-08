package com.systemdesign.lld.chess.extensions;

import java.time.Duration;

@FunctionalInterface
public interface TimeControl {
    long afterMove(long remaining);

    TimeControl SUDDEN_DEATH = remaining -> remaining;

    static TimeControl increment(Duration bonus) {
        if (bonus.isNegative()) {
            throw new IllegalArgumentException();
        }
        return remaining -> Math.addExact(remaining, bonus.toNanos());
    }
}
