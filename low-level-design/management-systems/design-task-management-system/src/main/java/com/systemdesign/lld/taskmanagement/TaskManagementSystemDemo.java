package com.systemdesign.lld.taskmanagement;

import com.systemdesign.lld.taskmanagement.extensions.Project;
import com.systemdesign.lld.taskmanagement.extensions.TaskOrder;

import java.time.LocalDate;
import java.util.Set;

public final class TaskManagementSystemDemo {
    public static void main(String[] args) throws Exception {
        var p = new Project(TaskOrder.DEADLINE, 1);
        p.observe(System.out::println);
        var t = p.add("Deploy", "Sam", LocalDate.EPOCH, 2, Set.of("ops"));
        p.advance(t.id());
        System.out.println(p.reminders(LocalDate.EPOCH));
    }
}
