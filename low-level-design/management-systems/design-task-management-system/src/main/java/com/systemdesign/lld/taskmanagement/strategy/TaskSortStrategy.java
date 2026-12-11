package com.systemdesign.lld.taskmanagement;

import java.util.List;

interface TaskSortStrategy {
    void sort(List<Task> tasks);
}
