package com.systemdesign.lld.library.strategy;

import com.systemdesign.lld.library.entities.BookCopy;

@FunctionalInterface
public interface SearchStrategy {
    boolean matches(BookCopy book, String term);
}
