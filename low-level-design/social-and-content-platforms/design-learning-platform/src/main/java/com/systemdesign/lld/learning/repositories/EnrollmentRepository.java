package com.systemdesign.lld.learning;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class EnrollmentRepository {
    private final Map<String, Enrollment> enrollments = new ConcurrentHashMap<>();

    public void save(Enrollment enrollment) {
        enrollments.put(enrollment.getId(), enrollment);
    }

    public Enrollment findById(String id) {
        return enrollments.get(id);
    }
}
