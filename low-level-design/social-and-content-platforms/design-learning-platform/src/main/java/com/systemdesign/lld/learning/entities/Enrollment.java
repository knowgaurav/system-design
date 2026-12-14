package com.systemdesign.lld.learning;

import java.util.HashSet;
import java.util.Set;

class Enrollment {
    public enum Status { IN_PROGRESS, COMPLETED }
    private final String id;
    private final Student student;
    private final Course course;
    private final Set<String> progress = new HashSet<>();
    private Status status;

    public Enrollment(String id, Student student, Course course) {
        this.id = id;
        this.student = student;
        this.course = course;
        this.status = Status.IN_PROGRESS;
    }

    public void markComponentComplete(String componentId) {
        boolean belongsToCourse = course.getContent().stream()
                .anyMatch(component -> component.getId().equals(componentId));
        if (!belongsToCourse) {
            throw new IllegalArgumentException("Component " + componentId + " is not part of this course");
        }
        progress.add(componentId);
    }

    public boolean isCourseCompleted() {
        return progress.size() == course.getContent().size();
    }

    public double getProgressPercentage() {
        int totalComponents = course.getContent().size();
        if (totalComponents == 0) {
            return 0.0;
        }
        return (double) progress.size() / totalComponents * 100;
    }

    public String getId() { return id; }
    public Student getStudent() { return student; }
    public Course getCourse() { return course; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
