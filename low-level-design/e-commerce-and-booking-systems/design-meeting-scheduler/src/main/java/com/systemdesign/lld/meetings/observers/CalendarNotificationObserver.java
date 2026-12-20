package com.systemdesign.lld.meetings.observers;

import com.systemdesign.lld.meetings.models.Meeting;

import java.util.Objects;
import java.util.function.Consumer;

public final class CalendarNotificationObserver implements MeetingObserver {
    private final Consumer<Meeting> sink;

    public CalendarNotificationObserver(Consumer<Meeting> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    public void onEvent(Meeting event) {
        sink.accept(event);
    }
}
