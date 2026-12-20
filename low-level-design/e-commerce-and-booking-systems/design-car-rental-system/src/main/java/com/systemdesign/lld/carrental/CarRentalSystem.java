package com.systemdesign.lld.carrental;

import com.systemdesign.lld.carrental.enums.ReservationStatus;
import com.systemdesign.lld.carrental.exceptions.CarRentalException;
import com.systemdesign.lld.carrental.models.Bill;
import com.systemdesign.lld.carrental.models.Location;
import com.systemdesign.lld.carrental.models.Reservation;
import com.systemdesign.lld.carrental.observers.RentalObserver;
import com.systemdesign.lld.carrental.strategies.PricingStrategy;
import com.systemdesign.lld.carrental.strategies.StandardPricingStrategy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Reservations use half-open date ranges, allowing returns and pickups on the same day. */
public final class CarRentalSystem {
    private final Map<String, Long> fleet = new TreeMap<>();
    private final Map<Long, Reservation> rentals = new HashMap<>();
    private long sequence;

    public synchronized void register(String car, long dailyRate) {
        if (car.isBlank() || dailyRate < 1 || fleet.putIfAbsent(car, dailyRate) != null) {
            throw new IllegalArgumentException("Invalid car");
        }
    }

    public synchronized List<String> available(LocalDate start, LocalDate end) {
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Invalid interval");
        }
        var busy = new HashSet<String>();
        for (Reservation rental : rentals.values()) {
            if (rental.overlaps(start, end)) {
                busy.add(rental.car());
            }
        }
        return fleet.keySet().stream().filter(car -> !busy.contains(car)).toList();
    }

    public synchronized Reservation book(
            String car, String driver, LocalDate start, LocalDate end) {
        if (driver.isBlank() || !fleet.containsKey(car)) {
            throw new IllegalArgumentException("Invalid rental");
        }
        if (!available(start, end).contains(car)) {
            throw new IllegalStateException("Car already booked");
        }
        long price =
                pricing.quote(
                        fleet.get(car),
                        start,
                        end,
                        fleet.size() - available(start, end).size(),
                        fleet.size());
        var rental = new Reservation(++sequence, car, driver, start, end, price);
        rentals.put(sequence, rental);
        return rental;
    }

    public synchronized boolean cancel(long id, String driver) {
        Reservation rental = rentals.get(id);
        boolean cancelled =
                !active.containsValue(id)
                        && rental != null
                        && rental.driver().equals(driver)
                        && rentals.remove(id, rental);
        if (cancelled) {
            closed.put(id, ReservationStatus.CANCELLED);
        }
        return cancelled;
    }

    private final Map<String, Location> locations = new TreeMap<>();
    private final Map<String, Long> active = new HashMap<>();
    private final Map<String, Integer> points = new HashMap<>();
    private final Map<String, List<Damage>> reports = new TreeMap<>();
    private final List<RentalObserver> observers = new CopyOnWriteArrayList<>();
    private PricingStrategy pricing = new StandardPricingStrategy();

    public record Damage(String description, long fee) {
        public Damage {
            if (fee < 0) {
                throw new IllegalArgumentException();
            }
        }
    }

    public synchronized void pricing(PricingStrategy strategy) {
        pricing = Objects.requireNonNull(strategy);
    }

    public void observe(RentalObserver listener) {
        observers.add(listener);
    }

    public synchronized void transfer(String car, Location destination) {
        if (!fleet.containsKey(car)
                || rentals.values().stream().anyMatch(r -> r.car().equals(car))) {
            throw new IllegalStateException("Vehicle unavailable");
        }
        locations.put(car, destination);
    }

    public synchronized List<String> at(Location site) {
        return locations.keySet().stream()
                .filter(c -> site.equals(locations.get(c)) && !active.containsKey(c))
                .toList();
    }

    public synchronized void pickup(long id, Location site, LocalDate today) {
        var r = rentals.get(id);
        if (r == null
                || today.isBefore(r.start())
                || !today.isBefore(r.end())
                || !site.equals(locations.get(r.car()))
                || active.putIfAbsent(r.car(), id) != null) {
            throw new IllegalStateException("Pickup unavailable");
        }
    }

    public Bill finish(long id, Location destination, Damage damage) {
        Bill bill;
        synchronized (this) {
            var r = rentals.get(id);
            if (r == null || !Objects.equals(active.get(r.car()), id)) {
                throw new IllegalStateException();
            }
            bill = new Bill(r.price(), damage.fee());
            bill.total();
            points.merge(r.driver(), Math.toIntExact(r.price() / 100), Math::addExact);
            if (damage.fee() > 0) {
                reports.computeIfAbsent(r.car(), k -> new ArrayList<>()).add(damage);
            }
            active.remove(r.car());
            rentals.remove(id);
            closed.put(id, ReservationStatus.RETURNED);
            locations.put(r.car(), destination);
        }
        observers.forEach(o -> o.onEvent(bill));
        return bill;
    }

    public synchronized int points(String driver) {
        return points.getOrDefault(driver, 0);
    }

    public synchronized List<Damage> history(String car) {
        return List.copyOf(reports.getOrDefault(car, List.of()));
    }

    private final Map<Long, ReservationStatus> closed = new HashMap<>();

    public synchronized ReservationStatus status(long id) {
        if (closed.containsKey(id)) {
            return closed.get(id);
        }
        if (!rentals.containsKey(id)) {
            throw new CarRentalException("Unknown booking");
        }
        return active.containsValue(id) ? ReservationStatus.ACTIVE : ReservationStatus.RESERVED;
    }
}
