package com.systemdesign.lld.taskmanagement.states;

public final class InProgressState implements TaskState {
    public String name() {
        return "InProgress";
    }

    public boolean allows(TaskState next) {
        return next instanceof BlockedState || next instanceof DoneState;
    }
}
