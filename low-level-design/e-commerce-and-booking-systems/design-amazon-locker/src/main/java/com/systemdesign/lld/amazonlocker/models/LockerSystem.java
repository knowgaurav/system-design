package com.systemdesign.lld.amazonlocker.models;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;
import com.systemdesign.lld.amazonlocker.exceptions.InvalidCodeException;
import com.systemdesign.lld.amazonlocker.exceptions.NoAvailableLockerException;
import com.systemdesign.lld.amazonlocker.exceptions.PackageAlreadyPickedUpException;
import com.systemdesign.lld.amazonlocker.exceptions.PackageExpiredException;
import com.systemdesign.lld.amazonlocker.services.NotificationService;
import com.systemdesign.lld.amazonlocker.strategies.LockerAssignmentStrategy;
import com.systemdesign.lld.amazonlocker.strategies.SmallestLockerStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Each occupied locker has one expiring pickup code. Expired parcels require collection by staff.
 */
public final class LockerSystem {
    private final Map<String, LockerSize> lockers;
    private final Map<String, LockerCode> occupied = new TreeMap<>();
    private final Duration window;

    public LockerSystem(Map<String, LockerSize> lockers, Duration window) {
        this.lockers = Map.copyOf(lockers);
        if (!window.isPositive()) {
            throw new IllegalArgumentException("Invalid pickup window");
        }
        this.window = window;
    }

    public synchronized LockerCode store(String parcel, LockerSize size, Instant now) {
        return store(parcel, size, now, new SmallestLockerStrategy());
    }

    public synchronized LockerCode store(
            String parcel, LockerSize size, Instant now, LockerAssignmentStrategy policy) {
        if (parcel.isBlank()
                || occupied.values().stream().anyMatch(p -> p.parcel().equals(parcel))) {
            throw new IllegalArgumentException("Invalid parcel");
        }
        String locker =
                lockers.keySet().stream()
                        .filter(
                                id ->
                                        !occupied.containsKey(id)
                                                && lockers.get(id).compareTo(size) >= 0)
                        .min(policy.order(lockers))
                        .orElseThrow(() -> new NoAvailableLockerException("No locker fits"));
        var pickup = new LockerCode(locker, parcel, UUID.randomUUID(), now.plus(window));
        occupied.put(locker, pickup);
        return pickup;
    }

    public synchronized String collect(String locker, UUID code, Instant now) {
        var pickup = occupied.get(locker);
        if (pickup == null || !pickup.code().equals(code) || !now.isBefore(pickup.expires())) {
            if (pickup == null) {
                throw new PackageAlreadyPickedUpException("Empty");
            }
            if (!now.isBefore(pickup.expires())) {
                throw new PackageExpiredException("Expired");
            }
            throw new InvalidCodeException("Wrong code");
        }
        occupied.remove(locker);
        collected.add(pickup.parcel());
        return pickup.parcel();
    }

    public synchronized List<String> removeExpired(Instant now) {
        var parcels = new ArrayList<String>();
        occupied.values()
                .removeIf(
                        p -> {
                            if (now.isBefore(p.expires())) {
                                return false;
                            }
                            parcels.add(p.parcel());
                            return true;
                        });
        return List.copyOf(parcels);
    }

    private final Set<String> collected = new HashSet<>();
    private final Map<String, Long> refunds = new HashMap<>();

    public LockerCode deliver(
            String parcel,
            LockerSize size,
            Instant now,
            LockerAssignmentStrategy policy,
            NotificationService channel) {
        var pickup = store(parcel, size, now, policy);
        channel.send(parcel, pickup);
        return pickup;
    }

    public synchronized LockerCode returnItem(
            String parcel, LockerSize size, long cents, Instant now) {
        if (!collected.contains(parcel) || cents < 1 || refunds.containsKey(parcel)) {
            throw new IllegalArgumentException("Invalid return");
        }
        var code = store(parcel, size, now);
        collected.remove(parcel);
        refunds.put(parcel, cents);
        return code;
    }

    public synchronized long approve(LockerCode receipt) {
        if (!refunds.containsKey(receipt.parcel())
                || !receipt.equals(occupied.get(receipt.locker()))) {
            throw new IllegalStateException("Return missing");
        }
        occupied.remove(receipt.locker());
        return refunds.remove(receipt.parcel());
    }
}
