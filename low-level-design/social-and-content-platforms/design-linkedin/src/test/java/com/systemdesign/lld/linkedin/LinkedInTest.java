package com.systemdesign.lld.linkedin;

public class LinkedInTest {
    public static void main(String[] args) throws Exception {
        if (!LinkedInTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var site = LinkedInSystem.getInstance();
        var member = new Member.Builder("Kai", "k@example.test").withSummary("Engineer").build();
        site.registerMember(member);
        assert site.getMemberById(member.getId()) == member;
        System.out.println("Passed — Member registration and lookup");
    }
}
