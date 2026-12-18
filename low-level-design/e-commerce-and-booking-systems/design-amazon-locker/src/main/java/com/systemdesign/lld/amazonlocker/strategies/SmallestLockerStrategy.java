package com.systemdesign.lld.amazonlocker;

import java.util.List;

class SmallestLockerStrategy implements LockerAssignmentStrategy {
    @Override
    public Locker assignLocker(LockerSize requiredSize, List<Locker> availableLockers) {
        LockerSize[] sizes = LockerSize.values();

        for (int i = requiredSize.ordinal(); i < sizes.length; i++) {
            LockerSize targetSize = sizes[i];
            for (Locker locker : availableLockers) {
                if (locker.getSize() == targetSize && locker.isAvailable()) {
                    return locker;
                }
            }
        }

        throw new NoAvailableLockerException(
            "No available locker for size " + requiredSize + " or larger"
        );
    }
}
