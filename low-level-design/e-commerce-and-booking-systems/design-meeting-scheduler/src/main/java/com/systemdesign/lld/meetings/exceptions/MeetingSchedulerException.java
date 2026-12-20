package com.systemdesign.lld.meetings.exceptions;

public final class MeetingSchedulerException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public MeetingSchedulerException(String message) {
        super(message);
    }
}
