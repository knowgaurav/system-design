# Design Learning Platform

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Composite`, `Enrollment`, `Factory`, `Progress Observer`

`Course` groups `CourseComponent` objects such as `Lecture` and `Quiz`. `Enrollment` associates one student with a course and tracks progress independently of the shared syllabus.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-learning-platform#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A student completes the final quiz from two devices. Both requests refer to the same component. Progress reaches 100% once and only one completion event should issue a certificate.

**Trace the demo** · [LearningPlatformDemo](./src/main/java/com/systemdesign/lld/learning/LearningPlatformDemo.java)

Watch Alice finish the components of Advanced Java. Progress reaches 100% before the certificate observer announces completion.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why keep progress off the course?** | The content is shared across students. The completion map belongs to one enrollment, so one student’s progress cannot affect another’s. |
| **How does a graded quiz fit?** | Grade the submission against the passing rule before marking that component complete. A failed attempt leaves the completion flag unchanged. |
| **When should the instructor be notified?** | Detect the transition from incomplete to complete while updating progress. `CertificateIssuer` and `InstructorNotifier` can then react independently. |
| **Where are prerequisites enforced?** | Check the student’s completed enrollments before creating the dependent enrollment. Reject a self-dependency so a course cannot require its own certificate. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class User {
        <<abstract>>
        -String id
        -String name
        -String email
    }

    class Student

    class Instructor

    class CourseComponent {
        <<interface>>
        +display() void
    }

    class Lecture {
        -String id
        -String title
        -int durationMinutes
        +display() void
    }

    class Quiz {
        -String id
        -String title
        -int questionCount
        +display() void
    }

    class Course {
        -String id
        -String title
        -Instructor instructor
        -List~CourseComponent~ content
        +addContent(CourseComponent component) void
        +display() void
    }

    class ContentFactory {
        +createLecture(String title, int duration) CourseComponent
        +createQuiz(String title, int questionCount) CourseComponent
    }

    class Enrollment {
        -String id
        -Student student
        -Course course
        -Map~String, Boolean~ progress
        -Status status
        +markComponentComplete(String componentId) void
        +isCourseCompleted() boolean
        +getProgressPercentage() double
    }

    class Status {
        <<enumeration>>
        IN_PROGRESS
        COMPLETED
    }

    class ProgressObserver {
        <<interface>>
        +onCourseCompleted(Enrollment enrollment) void
    }

    class InstructorNotifier {
        +onCourseCompleted(Enrollment enrollment) void
    }

    class CertificateIssuer {
        +onCourseCompleted(Enrollment enrollment) void
    }

    class UserRepository {
        -Map~String, User~ users
        +save(User user) void
        +findById(String id) User
    }

    class CourseRepository {
        -Map~String, Course~ courses
        +save(Course course) void
        +findById(String id) Course
    }

    class EnrollmentRepository {
        -Map~String, Enrollment~ enrollments
        +save(Enrollment enrollment) void
        +findById(String id) Enrollment
    }

    class EnrollmentService {
        -EnrollmentRepository enrollRepo
        -List~ProgressObserver~ observers
        +enrollStudent(Student student, Course course) Enrollment
        +markComponentAsComplete(String studentId, String courseId, String componentId) void
        +addObserver(ProgressObserver observer) void
    }

    class LearningPlatformFacade {
        -UserRepository userRepo
        -CourseRepository courseRepo
        -EnrollmentService enrollmentService
        +createStudent(String name, String email) Student
        +createInstructor(String name, String email) Instructor
        +createCourse(String title, Instructor instructor) Course
        +addLectureToCourse(String courseId, String title, int duration) void
        +addQuizToCourse(String courseId, String title, int questions) void
        +enrollStudent(String studentId, String courseId) Enrollment
        +completeComponent(String studentId, String courseId, String componentId) void
    }

    User <|-- Student
    User <|-- Instructor
    CourseComponent <|.. Lecture
    CourseComponent <|.. Quiz
    CourseComponent <|.. Course
    Course o--> Instructor
    Course o--> CourseComponent : content
    ContentFactory ..> Lecture : creates
    ContentFactory ..> Quiz : creates
    Enrollment *-- Status
    Enrollment o--> Student
    Enrollment o--> Course
    ProgressObserver <|.. InstructorNotifier
    ProgressObserver <|.. CertificateIssuer
    UserRepository o--> User : stores
    CourseRepository o--> Course : stores
    EnrollmentRepository o--> Enrollment : stores
    EnrollmentService o--> EnrollmentRepository
    EnrollmentService o--> ProgressObserver : observers
    EnrollmentService ..> Enrollment : creates
    LearningPlatformFacade o--> UserRepository
    LearningPlatformFacade o--> CourseRepository
    LearningPlatformFacade *-- EnrollmentService
    LearningPlatformFacade ..> ContentFactory : uses
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Mark one component | $O(1)$ | $O(1)$ | Expected map update, excluding a completion scan. |
| Recompute progress | $O(C)$ | $O(1)$ | Count completed flags among C course components. |

---

## Project Layout

```text
design-learning-platform/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/learning/
    │   ├── composite/
    │   │   ├── Course.java                # addContent(), display()
    │   │   ├── CourseComponent.java       # display()
    │   │   ├── Lecture.java               # CourseComponent · display()
    │   │   └── Quiz.java                  # CourseComponent · display()
    │   ├── entities/
    │   │   ├── Enrollment.java            # markComponentComplete()
    │   │   ├── Instructor.java            # Specializes User
    │   │   ├── Student.java               # Specializes User
    │   │   └── User.java                  # id, name, email
    │   ├── factory/
    │   │   └── ContentFactory.java        # createLecture(), createQuiz()
    │   ├── observers/
    │   │   ├── CertificateIssuer.java     # ProgressObserver · onCourseCompleted()
    │   │   ├── InstructorNotifier.java    # ProgressObserver · onCourseCompleted()
    │   │   └── ProgressObserver.java      # onCourseCompleted()
    │   ├── repositories/
    │   │   ├── CourseRepository.java      # save(), findById()
    │   │   ├── EnrollmentRepository.java  # save(), findById()
    │   │   └── UserRepository.java        # save(), findById()
    │   ├── service/
    │   │   └── EnrollmentService.java     # enrollStudent(), markComponentAsComplete()
    │   ├── LearningPlatformDemo.java      # Run the course scenarios
    │   └── LearningPlatformFacade.java    # addProgressObserver(), createStudent()
    └── test/java/com/systemdesign/lld/learning/
        └── LearningPlatformTest.java      # Progress across two lessons
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `composite` | [Course.java](./src/main/java/com/systemdesign/lld/learning/composite/Course.java) · [CourseComponent.java](./src/main/java/com/systemdesign/lld/learning/composite/CourseComponent.java) · [Lecture.java](./src/main/java/com/systemdesign/lld/learning/composite/Lecture.java) · [Quiz.java](./src/main/java/com/systemdesign/lld/learning/composite/Quiz.java) |
| `entities` | [Enrollment.java](./src/main/java/com/systemdesign/lld/learning/entities/Enrollment.java) · [Instructor.java](./src/main/java/com/systemdesign/lld/learning/entities/Instructor.java) · [Student.java](./src/main/java/com/systemdesign/lld/learning/entities/Student.java) · [User.java](./src/main/java/com/systemdesign/lld/learning/entities/User.java) |
| `factory` | [ContentFactory.java](./src/main/java/com/systemdesign/lld/learning/factory/ContentFactory.java) |
| `observers` | [CertificateIssuer.java](./src/main/java/com/systemdesign/lld/learning/observers/CertificateIssuer.java) · [InstructorNotifier.java](./src/main/java/com/systemdesign/lld/learning/observers/InstructorNotifier.java) · [ProgressObserver.java](./src/main/java/com/systemdesign/lld/learning/observers/ProgressObserver.java) |
| `repositories` | [CourseRepository.java](./src/main/java/com/systemdesign/lld/learning/repositories/CourseRepository.java) · [EnrollmentRepository.java](./src/main/java/com/systemdesign/lld/learning/repositories/EnrollmentRepository.java) · [UserRepository.java](./src/main/java/com/systemdesign/lld/learning/repositories/UserRepository.java) |
| `service` | [EnrollmentService.java](./src/main/java/com/systemdesign/lld/learning/service/EnrollmentService.java) |
| Main | [LearningPlatformDemo.java](./src/main/java/com/systemdesign/lld/learning/LearningPlatformDemo.java) · [LearningPlatformFacade.java](./src/main/java/com/systemdesign/lld/learning/LearningPlatformFacade.java) |
| Local test | [LearningPlatformTest.java](./src/test/java/com/systemdesign/lld/learning/LearningPlatformTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-learning-platform#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-learning-platform#5-run-and-test)

From this folder, run the local check for **progress across two lessons** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.learning.LearningPlatformTest
java -cp "$classes" com.systemdesign.lld.learning.LearningPlatformDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Progress across two lessons

----------- Course Structure -----------
Course: Advanced Java by Dr. Smith
  - Lecture: Introduction to Design Patterns (60 mins)
  - Quiz: SOLID Principles Quiz (10 questions)
  - Lecture: Advanced Concurrency (90 mins)

----------- Alice Enrolls and Makes Progress -----------
Alice enrolled in 'Advanced Java'.
Progress for Alice in 'Advanced Java': 33.33%
Progress for Alice in 'Advanced Java': 66.67%

----------- Alice Completes the Course (Triggers Observers) -----------
Progress for Alice in 'Advanced Java': 100.00%
--- OBSERVER (CertificateIssuer) ---
Issuing certificate to Alice for completing 'Advanced Java'.
------------------------------------
--- OBSERVER (InstructorNotifier) ---
Notifying instructor Dr. Smith that Alice has completed the course 'Advanced Java'.
-------------------------------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-learning-platform#6-concurrency-and-thread-safety)

Concurrent repository lookups still allow two callers to check enrollment simultaneously. Repeated completion of a lesson must leave the same progress count.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
public class Enrollment {
    private final Set<String> progress = ConcurrentHashMap.newKeySet();

    public synchronized void markComponentComplete(String componentId) {
        progress.add(componentId);
    }

    public synchronized boolean isCourseCompleted() {
        return progress.size() == course.getContent().size();
    }

}
```

```java
public void markComponentAsComplete(String studentId, String courseId, String componentId) {
    Enrollment enrollment = enrollRepo.findById(getEnrollmentId(studentId, courseId));
    if (enrollment == null) return;

    enrollment.markComponentComplete(componentId);

    synchronized (enrollment) {

        if (enrollment.isCourseCompleted() && enrollment.getStatus() == Status.IN_PROGRESS) {
            enrollment.setStatus(Status.COMPLETED);
            notifyCourseCompletion(enrollment);
        }
    }
    enrollRepo.save(enrollment);
}
```

```java
public class EnrollmentService {

    private final List<ProgressObserver> observers = new CopyOnWriteArrayList<>();

    public void addObserver(ProgressObserver observer) {
        observers.add(observer);
    }

    private void notifyCourseCompletion(Enrollment enrollment) {
        observers.forEach(o -> o.onCourseCompleted(enrollment));
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-learning-platform#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Certificates on Completion</summary>

```java
public class Certificate {
    private final String id = UUID.randomUUID().toString();
    private final String studentName;
    private final String courseTitle;
    private final LocalDate issuedOn = LocalDate.now();

    public Certificate(String studentName, String courseTitle) {
        this.studentName = studentName;
        this.courseTitle = courseTitle;
    }
}

public class CertificateIssuer implements ProgressObserver {
    @Override
    public void onCourseCompleted(Enrollment enrollment) {
        Certificate cert = new Certificate(
            enrollment.getStudent().getName(),
            enrollment.getCourse().getTitle());

    }
}
```

</details>

<details>
<summary>Course Prerequisites</summary>

```java
private final List<String> prerequisiteCourseIds = new ArrayList<>();
public List<String> getPrerequisiteCourseIds() { return prerequisiteCourseIds; }

for (String prereqId : course.getPrerequisiteCourseIds()) {
    Enrollment prior = enrollRepo.findById(getEnrollmentId(student.getId(), prereqId));
    if (prior == null || prior.getStatus() != Status.COMPLETED) {
        throw new IllegalStateException("Prerequisite not completed: " + prereqId);
    }
}
```

</details>

<details>
<summary>Graded Quizzes</summary>

```java
public class Quiz implements CourseComponent {
    private final int passingScore;

    public boolean isPassing(int score) {
        return score >= passingScore;
    }
}

public void markComponentComplete(String componentId) {
    CourseComponent component = findInCourse(componentId);
    if (component instanceof Quiz) {
        throw new IllegalArgumentException("Quizzes are completed via recordQuizScore");
    }
    progress.add(componentId);
}

public void recordQuizScore(Quiz quiz, int score) {
    if (quiz.isPassing(score)) {
        progress.add(quiz.getId());
    }
}
```

</details>

<details>
<summary>Ratings and Reviews</summary>

```java
public class Review {
    private final String studentId;
    private final int stars;
    private final String comment;

    public Review(String studentId, int stars, String comment) {
        if (stars < 1 || stars > 5) throw new IllegalArgumentException("stars must be 1-5");
        this.studentId = studentId;
        this.stars = stars;
        this.comment = comment;
    }
}

public void reviewCourse(String studentId, String courseId, int stars, String comment) {
    Enrollment enrollment = enrollmentService.findEnrollment(studentId, courseId);
    if (enrollment == null || enrollment.getStatus() != Status.COMPLETED) {
        throw new IllegalStateException("Only graduates can review this course");
    }
    reviewRepo.add(courseId, new Review(studentId, stars, comment));
}
```

</details>
