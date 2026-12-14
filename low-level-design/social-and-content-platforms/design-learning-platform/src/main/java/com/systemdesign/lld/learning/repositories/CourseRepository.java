package com.systemdesign.lld.learning;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class CourseRepository {
    private final Map<String, Course> courses = new ConcurrentHashMap<>();

    public void save(Course course) { courses.put(course.getId(), course); }

    public Course findById(String id) { return courses.get(id); }
}
