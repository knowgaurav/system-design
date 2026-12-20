package com.systemdesign.lld.meetings.observers;

import com.systemdesign.lld.meetings.models.Meeting;

@FunctionalInterface
public interface MeetingObserver {
    void onEvent(Meeting event);
}
