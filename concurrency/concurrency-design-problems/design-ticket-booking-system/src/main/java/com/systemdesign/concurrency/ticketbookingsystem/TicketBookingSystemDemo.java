package com.systemdesign.concurrency.ticketbookingsystem;

import java.time.Duration;
import java.util.Set;

public final class TicketBookingSystemDemo {
    public static void main(String[] args) throws Exception {
        var show = new TicketBookingSystem(Set.of("A1", "A2", "A3"), System::nanoTime);
        var hold = show.holdSeats(Set.of("A1", "A2"), "Mira", Duration.ofMinutes(3)).orElseThrow();
        System.out.println("Confirmed = " + show.confirmBooking(hold.id(), "Mira"));
        System.out.println("Free = " + show.availableSeats());
    }
}
