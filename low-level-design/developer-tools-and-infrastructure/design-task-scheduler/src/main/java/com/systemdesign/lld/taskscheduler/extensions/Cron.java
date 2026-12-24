package com.systemdesign.lld.taskscheduler.extensions;

import com.systemdesign.lld.taskscheduler.strategies.SchedulingStrategy;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public record Cron(String expression) implements SchedulingStrategy {
    private static final int[] LOW = {0, 0, 1, 1, 0}, HIGH = {59, 23, 31, 12, 6};

    public Cron {
        expression = expression.strip();
        String[] fields = expression.split(" +");
        if (fields.length != 5) {
            throw new IllegalArgumentException("Expected five fields");
        }
        for (int i = 0; i < 5; i++) {
            String f = fields[i];
            if (f.equals("*")) {
                continue;
            }
            if (f.startsWith("*/")) {
                if (Integer.parseInt(f.substring(2)) < 1) {
                    throw new IllegalArgumentException();
                }
            } else {
                int n = Integer.parseInt(f);
                if (n < LOW[i] || n > HIGH[i]) {
                    throw new IllegalArgumentException("Range");
                }
            }
        }
    }

    private static boolean match(String f, int value, int low) {
        return f.equals("*")
                || (f.startsWith("*/")
                        ? (value - low) % Integer.parseInt(f.substring(2)) == 0
                        : Integer.parseInt(f) == value);
    }

    public Optional<Instant> next(Instant last) {
        String[] f = expression.split(" +");
        var t = last.atZone(ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES).plusMinutes(1);
        var stop = t.plusYears(8);
        while (t.isBefore(stop)) {
            if (!match(f[3], t.getMonthValue(), 1)
                    || !match(f[2], t.getDayOfMonth(), 1)
                    || !match(f[4], t.getDayOfWeek().getValue() % 7, 0)) {
                t = t.plusDays(1).truncatedTo(ChronoUnit.DAYS);
                continue;
            }
            if (!match(f[1], t.getHour(), 0)) {
                t = t.plusHours(1).withMinute(0);
                continue;
            }
            if (match(f[0], t.getMinute(), 0)) {
                return Optional.of(t.toInstant());
            }
            t = t.plusMinutes(1);
        }
        return Optional.empty();
    }

    public String encoded() {
        return "cron " + expression;
    }
}
