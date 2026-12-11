package com.systemdesign.lld.taskmanagement.strategy;

import com.systemdesign.lld.taskmanagement.entities.Task;

public final class SortByDueDate implements TaskSortStrategy {
    public int compare(Task a, Task b) {
        return a.due().compareTo(b.due());
    }
}
