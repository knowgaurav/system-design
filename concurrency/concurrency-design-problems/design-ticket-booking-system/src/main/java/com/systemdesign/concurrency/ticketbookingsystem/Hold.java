package com.systemdesign.concurrency.ticketbookingsystem;

import java.util.Set;

public record Hold(long id, String user, Set<String> seats, long deadline) {
    public Hold {
        seats = Set.copyOf(seats);
    }
}
