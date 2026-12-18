package com.systemdesign.lld.amazonlocker;

import java.util.List;

interface LockerAssignmentStrategy {
    Locker assignLocker(LockerSize requiredSize, List<Locker> availableLockers);
}
