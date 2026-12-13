package com.systemdesign.lld.socialnetwork;

public class SocialNetworkTest {
    public static void main(String[] args) throws Exception {
        if (!SocialNetworkTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var social = new SocialNetworkFacade();
        var a = social.createUser("A", "a@example.test");
        var b = social.createUser("B", "b@example.test");
        social.addFriend(a.getId(), b.getId());
        var post = social.createPost(a.getId(), "Hello");
        assert social.getNewsFeed(b.getId()).contains(post);
        System.out.println("Passed — Friend posts in the feed");
    }
}
