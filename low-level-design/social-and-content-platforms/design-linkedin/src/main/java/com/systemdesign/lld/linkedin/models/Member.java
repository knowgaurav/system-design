package com.systemdesign.lld.linkedin.models;

import java.util.List;

public record Member(Profile profile, List<Education> education, List<Experience> experience) {
    public Member {
        education = List.copyOf(education);
        experience = List.copyOf(experience);
    }
}
