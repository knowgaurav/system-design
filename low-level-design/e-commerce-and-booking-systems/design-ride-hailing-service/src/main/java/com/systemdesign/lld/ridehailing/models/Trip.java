package com.systemdesign.lld.ridehailing.models;

import com.systemdesign.lld.ridehailing.enums.TripStatus;

public record Trip(
        long id,
        String rider,
        String driver,
        Location pickup,
        Location destination,
        long fare,
        Status status) {
    public enum Status {
        ASSIGNED,
        STARTED,
        FINISHED,
        CANCELLED
    }

    public TripStatus tripStatus() {
        return TripStatus.valueOf(status.name());
    }
}
