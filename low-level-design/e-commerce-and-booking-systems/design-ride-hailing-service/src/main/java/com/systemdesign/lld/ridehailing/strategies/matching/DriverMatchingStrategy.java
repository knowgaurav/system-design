package com.systemdesign.lld.ridehailing.strategies.matching;

import com.systemdesign.lld.ridehailing.enums.DriverStatus;
import com.systemdesign.lld.ridehailing.models.Driver;
import com.systemdesign.lld.ridehailing.models.Location;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@FunctionalInterface
public interface DriverMatchingStrategy {
    Optional<Driver> choose(Location pickup, List<Driver> drivers);

    DriverMatchingStrategy NEAREST =
            (p, drivers) ->
                    drivers.stream()
                            .filter(d -> d.status() == DriverStatus.AVAILABLE)
                            .min(Comparator.comparingLong(d -> d.position().distance(p)));
}
