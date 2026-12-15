package com.systemdesign.lld.linkedin.models;

import java.util.Set;

public record Profile(String name, Set<String> skills) {
    public Profile {
        skills = Set.copyOf(skills);
        if (name.isBlank()) {
            throw new IllegalArgumentException("Missing name");
        }
    }
}
