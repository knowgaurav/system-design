package com.systemdesign.lld.fooddelivery.strategies.assignment;

import com.systemdesign.lld.fooddelivery.models.Address;
import com.systemdesign.lld.fooddelivery.models.DeliveryAgent;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@FunctionalInterface
public interface DeliveryAssignmentStrategy {
    Optional<DeliveryAgent> select(List<DeliveryAgent> agents, Address restaurant);

    DeliveryAssignmentStrategy NEAREST =
            (agents, point) ->
                    agents.stream()
                            .min(Comparator.comparingLong(a -> a.location().distance(point)));
}
