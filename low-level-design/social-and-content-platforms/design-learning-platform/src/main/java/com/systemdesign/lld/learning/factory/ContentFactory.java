package com.systemdesign.lld.learning.factory;

import com.systemdesign.lld.learning.composite.Lecture;
import com.systemdesign.lld.learning.composite.Quiz;

import java.util.List;

public final class ContentFactory {
    private ContentFactory() {}

    public static Quiz quiz(String name, List<String> answers, int pass) {
        return new Quiz(name, answers, pass);
    }

    public static Lecture lecture(String name, String text) {
        return new Lecture(name, text);
    }
}
