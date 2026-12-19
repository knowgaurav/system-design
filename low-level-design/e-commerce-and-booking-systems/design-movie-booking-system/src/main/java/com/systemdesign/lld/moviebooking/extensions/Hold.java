package com.systemdesign.lld.moviebooking.extensions;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record Hold(UUID token, String customer, Set<String> seats, Instant expires) {
    public Hold {
        seats = Set.copyOf(seats);
    }
}
