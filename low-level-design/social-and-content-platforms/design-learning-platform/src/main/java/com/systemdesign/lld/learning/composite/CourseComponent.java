package com.systemdesign.lld.learning.composite;

@FunctionalInterface
public interface CourseComponent {
    String name();

    default int units() {
        return 1;
    }
}
