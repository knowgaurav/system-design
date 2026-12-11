package com.systemdesign.lld.taskmanagement;

import java.time.*;

public class TaskManagerTest {
    public static void main(String[] args) throws Exception {
        if (!TaskManagerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var system = new TaskManagementSystem();
        var user = system.createUser("Sam", "sam@example.test");
        var task = system.createTask("Build", "Compile", LocalDate.of(2030, 1, 2), TaskPriority.MEDIUM, user.getId());
        task.startProgress();
        assert system.listTasksByStatus(TaskStatus.IN_PROGRESS).contains(task);
        task.completeTask();
        assert system.listTasksByStatus(TaskStatus.DONE).contains(task);
        System.out.println("Passed — Task lifecycle and status lookup");
    }
}
