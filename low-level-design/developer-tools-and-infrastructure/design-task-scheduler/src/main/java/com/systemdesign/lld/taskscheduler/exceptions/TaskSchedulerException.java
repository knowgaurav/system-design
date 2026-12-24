package com.systemdesign.lld.taskscheduler.exceptions;

public final class TaskSchedulerException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public TaskSchedulerException(String message) {
        super(message);
    }
}
