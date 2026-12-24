package com.systemdesign.lld.taskscheduler.observers;

import com.systemdesign.lld.taskscheduler.ScheduledTask;
import com.systemdesign.lld.taskscheduler.enums.TaskStatus;

@FunctionalInterface
public interface TaskExecutionObserver {
    void onEvent(ScheduledTask job, TaskStatus status);
}
