package com.systemdesign.lld.library.strategy;

import com.systemdesign.lld.library.entities.BookCopy;

import java.util.Locale;

public final class SearchByTitleStrategy implements SearchStrategy {
    public boolean matches(BookCopy book, String term) {
        return book.title().toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));
    }
}
