package com.systemdesign.lld.parkinglot.models;

import java.time.Instant;

public record ParkingTicket(long id, String plate, String spot, Instant entered) {}
