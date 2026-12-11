package com.systemdesign.lld.taskmanagement;

interface TaskState {
    void startProgress(Task task);
    void completeTask(Task task);
    void blockTask(Task task);
    void reopenTask(Task task);
    TaskStatus getStatus();
}
