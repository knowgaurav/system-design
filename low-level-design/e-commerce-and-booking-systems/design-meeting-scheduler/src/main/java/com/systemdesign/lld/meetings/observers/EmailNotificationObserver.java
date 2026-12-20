package com.systemdesign.lld.meetings.observers;

import com.systemdesign.lld.meetings.models.Meeting;

import java.util.Objects;
import java.util.function.Consumer;

public final class EmailNotificationObserver implements MeetingObserver {
    private final Consumer<Meeting> sink;

    public EmailNotificationObserver(Consumer<Meeting> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    public void onEvent(Meeting event) {
        sink.accept(event);
    }
}
