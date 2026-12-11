package com.systemdesign.lld.taskmanagement.states;

public final class TodoState implements TaskState {
    public String name() {
        return "Todo";
    }

    public boolean allows(TaskState next) {
        return next instanceof InProgressState || next instanceof BlockedState;
    }
}
