package com.systemdesign.lld.meetings;

import java.time.*;

public class MeetingSchedulerTest {
    public static void main(String[] args) throws Exception {
        if (!MeetingSchedulerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var start = LocalDateTime.of(2030, 1, 1, 9, 0);
        var slot = new TimeSlot(start, start.plusHours(1));
        assert !slot.overlaps(new TimeSlot(start.plusHours(1), start.plusHours(2)));
        assert slot.overlaps(new TimeSlot(start.plusMinutes(30), start.plusMinutes(90)));
        System.out.println("Passed — Adjacent slots and overlap");
    }
}
