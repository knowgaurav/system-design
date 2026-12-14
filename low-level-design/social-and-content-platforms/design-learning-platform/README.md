# Design Learning Platform

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Enrollment, lesson progress

Publish a course with an ordered syllabus, enroll learners and resume at the first unfinished lesson.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class LearningPlatformDemo {
        +main()
    }
    class LearningPlatformFacade {
        +publish()
        +enroll()
        +complete()
        +percent()
    }
    class Course {
        +name()
        +units()
        +of()
    }
    class ContentFactory {
        +quiz()
        +lecture()
    }
    class EnrollmentService {
        +enroll()
    }
    class UserRepository {
        +save()
        +get()
    }
    class CourseRepository {
        +save()
        +get()
    }
    class Quiz {
        +passes()
    }
    LearningPlatformDemo ..> LearningPlatformFacade
    LearningPlatformDemo ..> Course
    LearningPlatformDemo ..> ContentFactory
    LearningPlatformFacade ..> Course
    LearningPlatformFacade ..> Quiz
    ContentFactory ..> Quiz
    EnrollmentService ..> LearningPlatformFacade
    EnrollmentService ..> UserRepository
    EnrollmentService ..> CourseRepository
    CourseRepository ..> Course
```

### Rules and scope

Course titles and lesson names within a course are unique. Re-enrollment preserves progress. Lessons can be completed out of order and repeated completion earns no extra credit.

## Complexity and Trade-offs

A set per enrollment makes progress calculation O(1). Lesson validation and finding the next lesson can scan all L lessons. Published syllabuses stay fixed.

## Extensions

Prerequisites, graded quizzes, one-time certificates, course reviews and ratings.

Course components are named within a fixed syllabus. A quiz must pass before it counts. Ratings replace each learner’s previous review.

## Concurrency and Thread Safety

Each completion checks enrollment and records the lesson once. The last completion reserves a certificate before releasing the lock and notifying observers.

## Test Coverage

- **Behavior**  [`progress`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java), [`access`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java), [`studentIsolation`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java), [`gradedQuiz`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java), [`requiredCourse`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java), [`enrollmentToCertificate`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java)
- **Concurrency**  [`oneCertificate`](./src/main/java/com/systemdesign/lld/learning/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`LearningPlatformDemo.java`](./src/main/java/com/systemdesign/lld/learning/LearningPlatformDemo.java)
- [`LearningPlatformFacade.java`](./src/main/java/com/systemdesign/lld/learning/LearningPlatformFacade.java)

**composite**

- [`Course.java`](./src/main/java/com/systemdesign/lld/learning/composite/Course.java)
- [`CourseComponent.java`](./src/main/java/com/systemdesign/lld/learning/composite/CourseComponent.java)
- [`Lecture.java`](./src/main/java/com/systemdesign/lld/learning/composite/Lecture.java)
- [`Quiz.java`](./src/main/java/com/systemdesign/lld/learning/composite/Quiz.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/learning/concurrency/ConcurrencyDemo.java)

**entities**

- [`Enrollment.java`](./src/main/java/com/systemdesign/lld/learning/entities/Enrollment.java)
- [`Instructor.java`](./src/main/java/com/systemdesign/lld/learning/entities/Instructor.java)
- [`Student.java`](./src/main/java/com/systemdesign/lld/learning/entities/Student.java)
- [`User.java`](./src/main/java/com/systemdesign/lld/learning/entities/User.java)

**factory**

- [`ContentFactory.java`](./src/main/java/com/systemdesign/lld/learning/factory/ContentFactory.java)

**observers**

- [`CertificateIssuer.java`](./src/main/java/com/systemdesign/lld/learning/observers/CertificateIssuer.java)
- [`InstructorNotifier.java`](./src/main/java/com/systemdesign/lld/learning/observers/InstructorNotifier.java)
- [`ProgressObserver.java`](./src/main/java/com/systemdesign/lld/learning/observers/ProgressObserver.java)

**repositories**

- [`CourseRepository.java`](./src/main/java/com/systemdesign/lld/learning/repositories/CourseRepository.java)
- [`EnrollmentRepository.java`](./src/main/java/com/systemdesign/lld/learning/repositories/EnrollmentRepository.java)
- [`UserRepository.java`](./src/main/java/com/systemdesign/lld/learning/repositories/UserRepository.java)

**service**

- [`EnrollmentService.java`](./src/main/java/com/systemdesign/lld/learning/service/EnrollmentService.java)

**tests**

- [`LearningPlatformTest.java`](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.learning.LearningPlatformTest
java -cp out com.systemdesign.lld.learning.LearningPlatformDemo
java -cp out com.systemdesign.lld.learning.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] progress
  [PASS] access
  [PASS] studentIsolation
  [PASS] gradedQuiz
  [PASS] requiredCourse
  [PASS] oneCertificate
  [PASS] enrollmentToCertificate
Results: 7 passed, 0 failed
Optional[Ada completed Types]
Verified oneCertificate
```
