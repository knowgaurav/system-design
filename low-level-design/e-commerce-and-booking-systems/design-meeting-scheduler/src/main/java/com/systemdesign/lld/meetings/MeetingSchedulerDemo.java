package com.systemdesign.lld.meetings;

import com.systemdesign.lld.meetings.models.TimeSlot;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

public final class MeetingSchedulerDemo {
    public static void main(String[] args) throws Exception {
        var scheduler = new MeetingScheduler(Map.of("Main", 6));
        scheduler.equip("Main", Set.of("TV"));
        var request =
                new MeetingScheduler.Request(
                        Set.of("A"),
                        new TimeSlot(Instant.EPOCH, Instant.EPOCH.plusSeconds(900)),
                        Set.of("TV"));
        System.out.println(scheduler.series(request, 2, Duration.ofDays(7)));
    }
}
