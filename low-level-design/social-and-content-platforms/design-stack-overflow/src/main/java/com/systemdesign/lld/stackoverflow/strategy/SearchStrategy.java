package com.systemdesign.lld.stackoverflow.strategy;

import com.systemdesign.lld.stackoverflow.entities.Question;

@FunctionalInterface
public interface SearchStrategy {
    boolean matches(Question q, String text);
}
