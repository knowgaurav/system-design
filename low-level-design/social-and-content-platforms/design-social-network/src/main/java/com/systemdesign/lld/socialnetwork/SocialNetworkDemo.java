package com.systemdesign.lld.socialnetwork;

public final class SocialNetworkDemo {
    public static void main(String[] args) throws Exception {
        var site = new SocialNetworkFacade();
        site.join("Chess", "A");
        site.join("Chess", "B");
        site.post("A", "Meet at noon", "Chess");
        site.page("News", "New event");
        System.out.println(site.ranked("B", 5));
    }
}
