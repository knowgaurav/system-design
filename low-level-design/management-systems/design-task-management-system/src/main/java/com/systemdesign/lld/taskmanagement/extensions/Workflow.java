package com.systemdesign.lld.taskmanagement.extensions;

import com.systemdesign.lld.taskmanagement.enums.TaskStatus;
import com.systemdesign.lld.taskmanagement.states.BlockedState;
import com.systemdesign.lld.taskmanagement.states.DoneState;
import com.systemdesign.lld.taskmanagement.states.InProgressState;
import com.systemdesign.lld.taskmanagement.states.TaskState;
import com.systemdesign.lld.taskmanagement.states.TodoState;

public final class Workflow {
    private Workflow() {}

    public static TaskState state(TaskStatus value) {
        return switch (value) {
            case TODO -> new TodoState();
            case IN_PROGRESS -> new InProgressState();
            case BLOCKED -> new BlockedState();
            case DONE -> new DoneState();
        };
    }

    public static TaskStatus next(TaskStatus status) {
        return switch (status) {
            case TODO, BLOCKED -> TaskStatus.IN_PROGRESS;
            case IN_PROGRESS -> TaskStatus.DONE;
            case DONE -> throw new IllegalStateException("Already complete");
        };
    }
}
