package com.systemdesign.lld.learning.repositories;

import com.systemdesign.lld.learning.composite.Course;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class CourseRepository {
    private final Map<String, Course> entries = new ConcurrentHashMap<>();

    public void save(String key, Course value) {
        entries.put(key, value);
    }

    public Optional<Course> get(String key) {
        return Optional.ofNullable(entries.get(key));
    }
}
