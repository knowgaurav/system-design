package com.systemdesign.lld.learning;

import java.util.ArrayList;
import java.util.List;

class EnrollmentService {
    private final EnrollmentRepository enrollRepo;
    private final List<ProgressObserver> observers = new ArrayList<>();

    public EnrollmentService(EnrollmentRepository enrollRepo) {
        this.enrollRepo = enrollRepo;
    }

    public Enrollment enrollStudent(Student student, Course course) {
        String enrollmentId = getEnrollmentId(student.getId(), course.getId());
        Enrollment existing = enrollRepo.findById(enrollmentId);
        if (existing != null) {
            return existing;
        }
        Enrollment enrollment = new Enrollment(enrollmentId, student, course);
        enrollRepo.save(enrollment);
        return enrollment;
    }

    private String getEnrollmentId (String studentId, String courseId) {
        return  studentId + "|" + courseId;
    }

    public void markComponentAsComplete(String studentId, String courseId, String componentId) {
        Enrollment enrollment = enrollRepo.findById(getEnrollmentId(studentId, courseId));
        if (enrollment == null) {
            throw new IllegalArgumentException("No enrollment found for student " + studentId + " in course " + courseId);
        }
        enrollment.markComponentComplete(componentId);
        System.out.println("Progress for " + enrollment.getStudent().getName() + " in '" + enrollment.getCourse().getTitle() + "': "
                + String.format("%.2f", enrollment.getProgressPercentage()) + "%");

        if (enrollment.getStatus() == Enrollment.Status.IN_PROGRESS && enrollment.isCourseCompleted()) {
            enrollment.setStatus(Enrollment.Status.COMPLETED);
            notifyCourseCompletion(enrollment);
        }

        enrollRepo.save(enrollment);
    }

    public void addObserver(ProgressObserver observer) { observers.add(observer); }

    private void notifyCourseCompletion(Enrollment enrollment) {
        observers.forEach(o -> o.onCourseCompleted(enrollment));
    }
}
