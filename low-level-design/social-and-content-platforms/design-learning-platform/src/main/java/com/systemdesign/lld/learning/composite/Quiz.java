package com.systemdesign.lld.learning.composite;

import java.util.List;
import java.util.stream.IntStream;

public record Quiz(String name, List<String> key, int pass) implements CourseComponent {
    public Quiz {
        key = List.copyOf(key);
        if (key.isEmpty() || pass < 1 || pass > 100) {
            throw new IllegalArgumentException();
        }
    }

    public boolean passes(List<String> answers) {
        return answers.size() == key.size()
                && 100L
                                * IntStream.range(0, key.size())
                                        .filter(i -> key.get(i).equals(answers.get(i)))
                                        .count()
                        >= pass * key.size();
    }
}
