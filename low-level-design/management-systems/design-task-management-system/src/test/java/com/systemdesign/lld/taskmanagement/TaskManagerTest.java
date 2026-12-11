package com.systemdesign.lld.taskmanagement;

import com.systemdesign.lld.taskmanagement.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.taskmanagement.entities.Tag;
import com.systemdesign.lld.taskmanagement.entities.TaskList;
import com.systemdesign.lld.taskmanagement.enums.TaskPriority;
import com.systemdesign.lld.taskmanagement.enums.TaskStatus;
import com.systemdesign.lld.taskmanagement.extensions.Project;
import com.systemdesign.lld.taskmanagement.extensions.TaskOrder;
import com.systemdesign.lld.taskmanagement.strategy.SortByDueDate;
import com.systemdesign.lld.taskmanagement.strategy.SortByPriority;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class TaskManagerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("handoffAndCompletion", TaskManagerTest::handoffAndCompletion);
        run("deadlines", TaskManagerTest::deadlines);
        run("immutablePreviousState", TaskManagerTest::immutablePreviousState);
        run("cycleAndCompletion", TaskManagerTest::cycleAndCompletion);
        run("savedView", TaskManagerTest::savedView);
        run("remindOnce", ConcurrencyDemo::remindOnce);
        run("sortBacklog", TaskManagerTest::sortBacklog);
        run("blockedWork", TaskManagerTest::blockedWork);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void handoffAndCompletion() {
        var tasks = new TaskManagementSystem();
        int id = tasks.create("Review", "Mei", LocalDate.EPOCH).id();
        if (!(tasks.advance(id).status() == TaskStatus.IN_PROGRESS)) {
            throw new AssertionError("tasks.advance(id).status()==TaskStatus.IN_PROGRESS");
        }
        tasks.assign(id, "Rob");
        if (!(tasks.pending("Mei").isEmpty())) {
            throw new AssertionError("tasks.pending(\"Mei\").isEmpty()");
        }
        if (!(tasks.advance(id).status() == TaskStatus.DONE && tasks.pending("Rob").isEmpty())) {
            throw new AssertionError(
                    "tasks.advance(id).status()==TaskStatus.DONE&&tasks.pending(\"Rob\").isEmpty()");
        }
        assertThrows(IllegalStateException.class, () -> tasks.advance(id));
    }

    private static void deadlines() {
        var tasks = new TaskManagementSystem();
        tasks.create("Later", "Ana", LocalDate.EPOCH.plusDays(1));
        var first = tasks.create("Today", "Ana", LocalDate.EPOCH);
        if (!(tasks.pending("Ana").getFirst().equals(first))) {
            throw new AssertionError("tasks.pending(\"Ana\").getFirst().equals(first)");
        }
        assertThrows(IllegalArgumentException.class, () -> tasks.assign(99, "Ana"));
    }

    private static void immutablePreviousState() {
        var manager = new TaskManagementSystem();
        var task = manager.create("Read", "A", LocalDate.EPOCH);
        manager.advance(task.id());
        if (!(task.status() == TaskStatus.TODO)) {
            throw new AssertionError("task.status()==TaskStatus.TODO");
        }
        assertThrows(UnsupportedOperationException.class, () -> manager.pending("A").clear());
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void cycleAndCompletion() {
        var p = new Project(TaskOrder.DEADLINE, 1);
        for (int i = 0; i < 2; i++) {
            p.add("Task", "X", LocalDate.EPOCH, i, Set.of());
        }
        p.requires(1, 2);
        p.advance(1);
        assertThrows(IllegalArgumentException.class, () -> p.requires(2, 1));
        assertThrows(IllegalStateException.class, () -> p.advance(1));
        p.advance(2);
        p.advance(2);
        check(p.advance(1).status() == TaskStatus.DONE, "p.advance(1).status()==TaskStatus.DONE");
    }

    private static void savedView() {
        var p = new Project(TaskOrder.DEADLINE, 1);
        p.save("ops", "ops");
        p.add("A", "X", LocalDate.EPOCH, 0, Set.of("ops"));
        check(
                p.view("ops").size() == 1
                        && p.reminders(LocalDate.EPOCH).size() == 1
                        && p.reminders(LocalDate.EPOCH).isEmpty(),
                "p.view(\"ops\").size()==1&&p.reminders(LocalDate.EPOCH).size()==1&&p.reminders(LocalDate.EPOCH).isEmpty()");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void sortBacklog() {
        var tasks = new TaskManagementSystem();
        var first = tasks.create("Plan", "Dev", LocalDate.EPOCH);
        var later = tasks.create("Incident", "Dev", LocalDate.EPOCH.plusDays(1));
        var list = new TaskList(new Tag("Ops").label(), List.of(later, first));
        check(
                list.sorted(new SortByDueDate()).equals(List.of(first, later)),
                "list.sorted(new SortByDueDate()).equals(List.of(first,later))");
        check(
                list.sorted(new SortByPriority(Map.of(later.id(), TaskPriority.URGENT)))
                        .equals(List.of(later, first)),
                "list.sorted(new"
                    + " SortByPriority(Map.of(later.id(),TaskPriority.URGENT))).equals(List.of(later,first))");
    }

    private static void blockedWork() {
        var tasks = new TaskManagementSystem();
        var task = tasks.create("Audit", "Lee", LocalDate.EPOCH);
        tasks.transition(task.id(), TaskStatus.BLOCKED);
        assertThrows(
                IllegalStateException.class, () -> tasks.transition(task.id(), TaskStatus.DONE));
        check(
                tasks.advance(task.id()).status() == TaskStatus.IN_PROGRESS,
                "tasks.advance(task.id()).status()==TaskStatus.IN_PROGRESS");
        check(
                tasks.advance(task.id()).status() == TaskStatus.DONE,
                "tasks.advance(task.id()).status()==TaskStatus.DONE");
        check(tasks.history().size() == 4, "tasks.history().size()==4");
    }
}
