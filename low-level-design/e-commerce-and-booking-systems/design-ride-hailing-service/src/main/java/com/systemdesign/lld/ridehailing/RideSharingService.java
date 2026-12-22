package com.systemdesign.lld.ridehailing;

import com.systemdesign.lld.ridehailing.enums.RideType;
import com.systemdesign.lld.ridehailing.models.Location;
import com.systemdesign.lld.ridehailing.models.Rider;
import com.systemdesign.lld.ridehailing.models.Trip;
import com.systemdesign.lld.ridehailing.observer.TripObserver;
import com.systemdesign.lld.ridehailing.strategies.pricing.FlatRatePricingStrategy;
import com.systemdesign.lld.ridehailing.strategies.pricing.PricingStrategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

/** Dispatch by Manhattan distance. Drivers can serve one active trip at a time. */
public final class RideSharingService {
    private final Map<String, Location> locations = new TreeMap<>();
    private final Set<String> busy = new HashSet<>();
    private final Map<Long, Trip> rides = new HashMap<>();

    public synchronized void online(String driver, Location position) {
        if (driver.isBlank() || busy.contains(driver)) {
            throw new IllegalArgumentException("Driver unavailable");
        }
        locations.put(driver, Objects.requireNonNull(position));
    }

    public synchronized Trip request(String rider, Location pickup, Location destination) {
        if (rider.isBlank() || pickup.equals(destination)) {
            throw new IllegalArgumentException("Invalid request");
        }
        String driver =
                locations.keySet().stream()
                        .filter(d -> !busy.contains(d))
                        .min(Comparator.comparingLong(d -> locations.get(d).distance(pickup)))
                        .orElseThrow(() -> new IllegalStateException("No drivers"));
        long fare = pricing.fare(pickup.distance(destination), busy.size(), locations.size());
        Trip ride =
                new Trip(
                        rides.size() + 1L,
                        rider,
                        driver,
                        pickup,
                        destination,
                        fare,
                        Trip.Status.ASSIGNED);
        busy.add(driver);
        rides.put(ride.id(), ride);
        passengers.put(ride.id(), new ArrayList<>(List.of(rider)));
        return ride;
    }

    public synchronized Trip update(long id, Trip.Status next) {
        var ride = rides.get(id);
        if (ride == null) {
            throw new IllegalArgumentException("Unknown ride");
        }
        boolean valid =
                switch (ride.status()) {
                    case ASSIGNED -> next == Trip.Status.STARTED || next == Trip.Status.CANCELLED;
                    case STARTED -> next == Trip.Status.FINISHED;
                    default -> false;
                };
        if (!valid) {
            throw new IllegalStateException("Invalid ride transition");
        }
        if (next == Trip.Status.FINISHED) {
            locations.put(ride.driver(), ride.destination());
        }
        if (next != Trip.Status.STARTED) {
            busy.remove(ride.driver());
        }
        Trip updated =
                new Trip(
                        id,
                        ride.rider(),
                        ride.driver(),
                        ride.pickup(),
                        ride.destination(),
                        ride.fare(),
                        next);
        rides.put(id, updated);
        events.add(updated);
        return updated;
    }

    private PricingStrategy pricing = new FlatRatePricingStrategy();
    private final Map<Long, List<String>> passengers = new TreeMap<>();
    private final Map<Long, Map<String, Integer>> reviews = new HashMap<>();
    private final Queue<Trip> events = new ConcurrentLinkedQueue<>();
    private final List<TripObserver> observers = new CopyOnWriteArrayList<>();
    private final Set<Long> shared = new TreeSet<>();

    public synchronized void pricing(PricingStrategy strategy) {
        pricing = Objects.requireNonNull(strategy);
    }

    public void observe(TripObserver listener) {
        observers.add(listener);
    }

    public void dispatchEvents() {
        for (Trip trip; (trip = events.poll()) != null; ) {
            for (var listener : observers) {
                listener.onEvent(trip);
            }
        }
    }

    public synchronized Trip pool(String rider, Location start, Location end) {
        if (rider.isBlank()) {
            throw new IllegalArgumentException();
        }
        for (long id : shared) {
            Trip r = rides.get(id);
            var people = passengers.get(id);
            if (r.status() == Trip.Status.ASSIGNED
                    && r.pickup().equals(start)
                    && r.destination().equals(end)
                    && people.size() < 4) {
                if (!people.contains(rider)) {
                    people.add(rider);
                }
                return r;
            }
        }
        Trip created = request(rider, start, end);
        shared.add(created.id());
        return created;
    }

    public synchronized long share(long id, String rider) {
        var list = passengers.get(id);
        int index = list.indexOf(rider);
        if (index < 0) {
            throw new IllegalArgumentException();
        }
        long fare = rides.get(id).fare();
        return fare / list.size() + (index < fare % list.size() ? 1 : 0);
    }

    public synchronized void rate(long id, String rider, int stars) {
        if (stars < 1
                || stars > 5
                || rides.get(id).status() != Trip.Status.FINISHED
                || !passengers.get(id).contains(rider)) {
            throw new IllegalArgumentException();
        }
        reviews.computeIfAbsent(id, k -> new HashMap<>()).put(rider, stars);
    }

    public synchronized double rating(String driver) {
        return reviews.entrySet().stream()
                .filter(e -> rides.get(e.getKey()).driver().equals(driver))
                .flatMap(e -> e.getValue().values().stream())
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);
    }

    public synchronized Trip request(Rider rider, Location start, Location end, RideType type) {
        return type == RideType.POOL
                ? pool(rider.name(), start, end)
                : request(rider.name(), start, end);
    }
}
