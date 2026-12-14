package com.systemdesign.lld.learning;

import com.systemdesign.lld.learning.composite.Course;
import com.systemdesign.lld.learning.composite.Lecture;
import com.systemdesign.lld.learning.composite.Quiz;
import com.systemdesign.lld.learning.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.learning.entities.Enrollment;
import com.systemdesign.lld.learning.entities.Instructor;
import com.systemdesign.lld.learning.entities.Student;
import com.systemdesign.lld.learning.observers.CertificateIssuer;
import com.systemdesign.lld.learning.observers.InstructorNotifier;
import com.systemdesign.lld.learning.repositories.CourseRepository;
import com.systemdesign.lld.learning.repositories.EnrollmentRepository;
import com.systemdesign.lld.learning.repositories.UserRepository;
import com.systemdesign.lld.learning.service.EnrollmentService;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class LearningPlatformTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("progress", LearningPlatformTest::progress);
        run("access", LearningPlatformTest::access);
        run("studentIsolation", LearningPlatformTest::studentIsolation);
        run("gradedQuiz", LearningPlatformTest::gradedQuiz);
        run("requiredCourse", LearningPlatformTest::requiredCourse);
        run("oneCertificate", ConcurrencyDemo::oneCertificate);
        run("enrollmentToCertificate", LearningPlatformTest::enrollmentToCertificate);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void progress() {
        var platform = new LearningPlatformFacade();
        platform.publish(new Course("Java", List.of("Types", "Loops")));
        platform.enroll("A", "Java");
        platform.complete("A", "Java", "Types");
        platform.enroll("A", "Java");
        if (!(platform.percent("A", "Java") == 50)) {
            throw new AssertionError("platform.percent(\"A\",\"Java\")==50");
        }
        if (!(platform.next("A", "Java").orElseThrow().equals("Loops"))) {
            throw new AssertionError(
                    "platform.next(\"A\",\"Java\").orElseThrow().equals(\"Loops\")");
        }
        platform.complete("A", "Java", "Loops");
        if (!(platform.next("A", "Java").isEmpty())) {
            throw new AssertionError("platform.next(\"A\",\"Java\").isEmpty()");
        }
    }

    private static void access() {
        var platform = new LearningPlatformFacade();
        platform.publish(new Course("Java", List.of("Types")));
        assertThrows(IllegalStateException.class, () -> platform.complete("B", "Java", "Types"));
        platform.enroll("B", "Java");
        assertThrows(IllegalArgumentException.class, () -> platform.complete("B", "Java", "Loops"));
    }

    private static void studentIsolation() {
        var platform = new LearningPlatformFacade();
        platform.publish(new Course("SQL", List.of("Join", "Sort")));
        platform.enroll("A", "SQL");
        platform.enroll("B", "SQL");
        platform.complete("A", "SQL", "Sort");
        platform.complete("A", "SQL", "Sort");
        if (!(platform.percent("A", "SQL") == 50 && platform.percent("B", "SQL") == 0)) {
            throw new AssertionError(
                    "platform.percent(\"A\",\"SQL\")==50&&platform.percent(\"B\",\"SQL\")==0");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void gradedQuiz() {
        var s = new LearningPlatformFacade();
        s.publish(new Course("A", List.of("Q")));
        s.quiz("A", new Quiz("Q", List.of("x"), 100));
        s.enroll("P", "A");
        assertThrows(IllegalStateException.class, () -> s.complete("P", "A", "Q"));
        check(
                !s.submit("P", "A", "Q", List.of("z")) && s.submit("P", "A", "Q", List.of("x")),
                "!s.submit(\"P\",\"A\",\"Q\",List.of(\"z\"))&&s.submit(\"P\",\"A\",\"Q\",List.of(\"x\"))");
        s.review("P", "A", 5, "Nice");
        check(s.rating("A") == 5, "s.rating(\"A\")==5");
    }

    private static void requiredCourse() {
        var s = new LearningPlatformFacade();
        for (String c : List.of("A", "B")) {
            s.publish(new Course(c, List.of("Q")));
        }
        s.require("B", "A");
        assertThrows(IllegalStateException.class, () -> s.enroll("P", "B"));
        s.enroll("P", "A");
        s.complete("P", "A", "Q");
        s.enroll("P", "B");
        check(s.percent("P", "B") == 0, "s.percent(\"P\",\"B\")==0");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void enrollmentToCertificate() {
        var site = new LearningPlatformFacade();
        var users = new UserRepository();
        var courses = new CourseRepository();
        var instructor = new Instructor("Jo");
        var student = new Student("Lee");
        users.save(instructor.name(), instructor);
        users.save(student.name(), student);
        var course = Course.of("Java", List.of(new Lecture("Locks", "Synchronization")));
        site.publish(course);
        courses.save(course.name(), course);
        var enrollment = new EnrollmentService(site, users, courses);
        var records = new EnrollmentRepository();
        var certificates = new CertificateIssuer();
        site.observe(certificates);
        var sent = new ArrayList<String>();
        site.observe(new InstructorNotifier(sent::add));
        assertThrows(
                IllegalArgumentException.class,
                () -> enrollment.enroll(instructor.name(), course.name()));
        var key = new Enrollment(student.name(), course.name());
        enrollment.enroll(key.student(), key.course());
        site.complete(key.student(), key.course(), "Locks");
        records.save(key, Set.of("Locks"));
        check(
                records.get(key).orElseThrow().size() == course.units()
                        && certificates.issued(key)
                        && sent.size() == 1,
                "records.get(key).orElseThrow().size()==course.units()&&certificates.issued(key)&&sent.size()==1");
    }
}
