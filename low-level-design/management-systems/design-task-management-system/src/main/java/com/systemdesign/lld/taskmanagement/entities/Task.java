package com.systemdesign.lld.taskmanagement.entities;

import com.systemdesign.lld.taskmanagement.enums.TaskStatus;

import java.time.LocalDate;

public record Task(int id, String title, String owner, LocalDate due, TaskStatus status) {}
