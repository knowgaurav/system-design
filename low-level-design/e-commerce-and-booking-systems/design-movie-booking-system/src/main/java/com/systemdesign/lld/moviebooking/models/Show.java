package com.systemdesign.lld.moviebooking.models;

import java.time.Instant;

public record Show(Screen screen, Instant start, long price) {
    public Show {
        if (price <= 0) {
            throw new IllegalArgumentException();
        }
    }
}
