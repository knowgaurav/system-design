package com.systemdesign.lld.learning.composite;

import java.util.HashSet;
import java.util.List;

public record Course(String title, List<String> lessons) implements CourseComponent {
    public Course {
        lessons = List.copyOf(lessons);
        if (title.isBlank()
                || lessons.isEmpty()
                || new HashSet<>(lessons).size() != lessons.size()) {
            throw new IllegalArgumentException("Invalid syllabus");
        }
    }

    public String name() {
        return title;
    }

    public int units() {
        return lessons.size();
    }

    public static Course of(String title, List<CourseComponent> items) {
        return new Course(title, items.stream().map(CourseComponent::name).toList());
    }
}
