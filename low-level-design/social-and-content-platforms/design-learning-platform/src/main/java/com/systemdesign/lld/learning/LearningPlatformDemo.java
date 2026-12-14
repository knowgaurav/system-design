package com.systemdesign.lld.learning;

import com.systemdesign.lld.learning.composite.Course;
import com.systemdesign.lld.learning.factory.ContentFactory;

import java.util.List;

public final class LearningPlatformDemo {
    public static void main(String[] args) throws Exception {
        var site = new LearningPlatformFacade();
        site.publish(new Course("Types", List.of("Exam")));
        site.quiz("Types", ContentFactory.quiz("Exam", List.of("int"), 100));
        site.enroll("Ada", "Types");
        site.submit("Ada", "Types", "Exam", List.of("int"));
        System.out.println(site.certificate("Ada", "Types"));
    }
}
