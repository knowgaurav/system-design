package com.systemdesign.lld.taskscheduler.observers;

import com.systemdesign.lld.taskscheduler.ScheduledTask;
import com.systemdesign.lld.taskscheduler.enums.TaskStatus;

public final class LoggingObserver implements TaskExecutionObserver {
    public void onEvent(ScheduledTask job, TaskStatus status) {
        System.out.println(job.key() + " " + status);
    }
}
