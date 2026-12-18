package com.systemdesign.lld.amazonlocker.models;

import com.systemdesign.lld.amazonlocker.enums.LockerStatus;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

public record LockerLocation(String name, List<Locker> lockers) {
    public LockerLocation {
        lockers = List.copyOf(lockers);
    }

    public LockerSystem open(Duration window) {
        return new LockerSystem(
                lockers.stream()
                        .filter(l -> l.status() == LockerStatus.FREE)
                        .collect(Collectors.toMap(Locker::id, Locker::size)),
                window);
    }
}
