package com.systemdesign.lld.taskmanagement.states;

public final class BlockedState implements TaskState {
    public String name() {
        return "Blocked";
    }

    public boolean allows(TaskState next) {
        return next instanceof TodoState || next instanceof InProgressState;
    }
}
