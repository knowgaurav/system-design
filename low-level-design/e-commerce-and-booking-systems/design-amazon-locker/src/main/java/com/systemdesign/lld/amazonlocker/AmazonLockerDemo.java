package com.systemdesign.lld.amazonlocker;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;
import com.systemdesign.lld.amazonlocker.models.LockerSystem;
import com.systemdesign.lld.amazonlocker.services.ConsoleNotificationService;
import com.systemdesign.lld.amazonlocker.strategies.SmallestLockerStrategy;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

public final class AmazonLockerDemo {
    public static void main(String[] args) throws Exception {
        var hub = new LockerSystem(Map.of("L", LockerSize.EXTRA_LARGE), Duration.ofDays(2));
        var pickup =
                hub.deliver(
                        "Box",
                        LockerSize.LARGE,
                        Instant.EPOCH,
                        new SmallestLockerStrategy(),
                        new ConsoleNotificationService());
        hub.collect("L", pickup.code(), Instant.EPOCH);
        System.out.println(
                "Refund = "
                        + hub.approve(hub.returnItem("Box", LockerSize.LARGE, 250, Instant.EPOCH)));
    }
}
