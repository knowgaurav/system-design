package com.systemdesign.lld.stackoverflow;

import java.util.*;

public class StackOverflowTest {
    public static void main(String[] args) throws Exception {
        if (!StackOverflowTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var site = new StackOverflowService();
        var u = site.createUser("Alex");
        var q = site.postQuestion(u.getId(), "Why?", "Details", Set.of(new Tag("java")));
        var a = site.postAnswer(u.getId(), q.getId(), "Answer");
        site.addComment(u.getId(), a.getId(), "Clarification");
        assert q.getComments().isEmpty();
        assert a.getComments().size() == 1;
        System.out.println("Passed — Comments attached to the right post");
    }
}
