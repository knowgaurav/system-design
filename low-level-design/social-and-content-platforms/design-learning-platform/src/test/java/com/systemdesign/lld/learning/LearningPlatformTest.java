package com.systemdesign.lld.learning;

public class LearningPlatformTest {
    public static void main(String[] args) throws Exception {
        if (!LearningPlatformTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var course = new Course("Trees", new Instructor("I", "i@example.test"));
        course.addContent(new Lecture("a", "Intro", 10));
        course.addContent(new Lecture("b", "DFS", 20));
        var item = new Enrollment("E", new Student("S", "s@example.test"), course);
        item.markComponentComplete("a");
        assert item.getProgressPercentage() == 50;
        item.markComponentComplete("b");
        assert item.isCourseCompleted();
        System.out.println("Passed — Progress across two lessons");
    }
}
