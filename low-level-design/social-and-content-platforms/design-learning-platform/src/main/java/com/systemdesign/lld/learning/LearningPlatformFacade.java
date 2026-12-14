package com.systemdesign.lld.learning;

class LearningPlatformFacade {
    private final UserRepository userRepo;
    private final CourseRepository courseRepo;
    private final EnrollmentService enrollmentService;

    public LearningPlatformFacade(UserRepository userRepo, CourseRepository courseRepo,
                                  EnrollmentRepository enrollmentRepo) {
        this.userRepo = userRepo;
        this.courseRepo = courseRepo;
        this.enrollmentService = new EnrollmentService(enrollmentRepo);
    }

    public void addProgressObserver(ProgressObserver observer) {
        enrollmentService.addObserver(observer);
    }

    public Student createStudent(String name, String email) {
        Student student = new Student(name, email);
        userRepo.save(student);
        return student;
    }

    public Instructor createInstructor(String name, String email) {
        Instructor instructor = new Instructor(name, email);
        userRepo.save(instructor);
        return instructor;
    }

    public Course createCourse(String title, Instructor instructor) {
        Course course = new Course(title, instructor);
        courseRepo.save(course);
        return course;
    }

    public void addLectureToCourse(String courseId, String title, int duration) {
        Course course = courseRepo.findById(courseId);
        CourseComponent lecture = ContentFactory.createLecture(title, duration);
        course.addContent(lecture);
    }

    public void addQuizToCourse(String courseId, String title, int questions) {
        Course course = courseRepo.findById(courseId);
        CourseComponent quiz = ContentFactory.createQuiz(title, questions);
        course.addContent(quiz);
    }

    public Enrollment enrollStudent(String studentId, String courseId) {
        User user = userRepo.findById(studentId);
        if (!(user instanceof Student)) {
            throw new IllegalArgumentException("User " + studentId + " is not a student");
        }
        Course course = courseRepo.findById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("Course " + courseId + " not found");
        }
        return enrollmentService.enrollStudent((Student) user, course);
    }

    public void completeComponent(String studentId, String courseId, String componentId) {
        enrollmentService.markComponentAsComplete(studentId, courseId, componentId);
    }
}
