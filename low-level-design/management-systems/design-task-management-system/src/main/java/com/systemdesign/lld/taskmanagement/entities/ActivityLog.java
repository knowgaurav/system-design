package com.systemdesign.lld.taskmanagement.entities;

import java.time.Instant;

public record ActivityLog(Task before, Task after, Instant changed) {}
