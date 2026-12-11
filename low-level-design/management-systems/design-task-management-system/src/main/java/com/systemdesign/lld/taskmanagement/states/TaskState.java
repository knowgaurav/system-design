package com.systemdesign.lld.taskmanagement.states;

public interface TaskState {
    String name();

    boolean allows(TaskState next);
}
