package com.systemdesign.lld.taskmanagement.states;

public final class DoneState implements TaskState {
    public String name() {
        return "Done";
    }

    public boolean allows(TaskState next) {
        return false;
    }
}
