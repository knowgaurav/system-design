package com.systemdesign.lld.stackoverflow.strategy;

import com.systemdesign.lld.stackoverflow.entities.Question;

import java.util.Arrays;
import java.util.Locale;

public final class KeywordSearchStrategy implements SearchStrategy {
    public boolean matches(Question q, String text) {
        var content = q.title.toLowerCase(Locale.ROOT);
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("\\s+"))
                .allMatch(content::contains);
    }
}
