package com.systemdesign.lld.learning.service;

import com.systemdesign.lld.learning.LearningPlatformFacade;
import com.systemdesign.lld.learning.entities.Student;
import com.systemdesign.lld.learning.repositories.CourseRepository;
import com.systemdesign.lld.learning.repositories.UserRepository;

public record EnrollmentService(
        LearningPlatformFacade site, UserRepository users, CourseRepository courses) {
    public void enroll(String student, String title) {
        if (!(users.get(student).orElseThrow() instanceof Student)
                || courses.get(title).isEmpty()) {
            throw new IllegalArgumentException();
        }
        site.enroll(student, title);
    }
}
