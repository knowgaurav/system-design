package com.systemdesign.lld.taskscheduler.tasks;

public record PrintMessageTask(String description) implements Task {
    public void run() {
        System.out.println(description);
    }
}
