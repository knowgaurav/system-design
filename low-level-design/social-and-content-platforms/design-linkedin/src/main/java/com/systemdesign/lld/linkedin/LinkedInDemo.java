package com.systemdesign.lld.linkedin;

import com.systemdesign.lld.linkedin.models.Profile;

import java.util.List;
import java.util.Set;

public final class LinkedInDemo {
    public static void main(String[] args) throws Exception {
        var site = new LinkedInSystem();
        for (String user : List.of("Ada", "Jo")) {
            site.register(new Profile(user, Set.of("SQL")));
        }
        site.invite("Ada", "Jo");
        site.accept("Jo", "Ada");
        site.send("Jo", "Ada", "Hello");
        site.endorse("Jo", "Ada", "SQL");
        System.out.println(site.conversation("Ada", "Jo"));
        System.out.println(site.jobs());
    }
}
