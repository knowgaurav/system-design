package com.systemdesign.lld.stackoverflow.strategy;

import com.systemdesign.lld.stackoverflow.entities.Question;

public final class UserSearchStrategy implements SearchStrategy {
    public boolean matches(Question q, String text) {
        return q.author.equals(text);
    }
}
