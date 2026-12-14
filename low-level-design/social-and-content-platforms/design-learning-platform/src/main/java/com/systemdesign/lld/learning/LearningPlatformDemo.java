package com.systemdesign.lld.learning;

public class LearningPlatformDemo {
    public static void main(String[] args) {

        UserRepository userRepo = new UserRepository();
        CourseRepository courseRepo = new CourseRepository();
        EnrollmentRepository enrollmentRepo = new EnrollmentRepository();
        LearningPlatformFacade platform = new LearningPlatformFacade(userRepo, courseRepo, enrollmentRepo);
        platform.addProgressObserver(new CertificateIssuer());
        platform.addProgressObserver(new InstructorNotifier());

        Instructor instructor = platform.createInstructor("Dr. Smith", "smith@algomaster.io");
        Student alice = platform.createStudent("Alice", "alice@algomaster.io");
        Course javaCourse = platform.createCourse("Advanced Java", instructor);

        platform.addLectureToCourse(javaCourse.getId(), "Introduction to Design Patterns", 60);
        platform.addQuizToCourse(javaCourse.getId(), "SOLID Principles Quiz", 10);
        platform.addLectureToCourse(javaCourse.getId(), "Advanced Concurrency", 90);

        System.out.println("----------- Course Structure -----------");
        javaCourse.display();

        System.out.println("\n----------- Alice Enrolls and Makes Progress -----------");
        Enrollment alicesEnrollment = platform.enrollStudent(alice.getId(), javaCourse.getId());
        if (alicesEnrollment == null) { System.out.println("Enrollment failed."); return; }

        System.out.println(alice.getName() + " enrolled in '" + javaCourse.getTitle() + "'.");

        String firstLectureId = javaCourse.getContent().get(0).getId();
        platform.completeComponent(alice.getId(), javaCourse.getId(), firstLectureId);

        String quizId = javaCourse.getContent().get(1).getId();
        platform.completeComponent(alice.getId(), javaCourse.getId(), quizId);

        System.out.println("\n----------- Alice Completes the Course (Triggers Observers) -----------");

        String secondLectureId = javaCourse.getContent().get(2).getId();
        platform.completeComponent(alice.getId(), javaCourse.getId(), secondLectureId);
    }
}
