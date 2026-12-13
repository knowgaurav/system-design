package com.systemdesign.lld.socialnetwork.repositories;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class UserRepository {
    private final Map<String, Set<String>> groups = new HashMap<>();

    public void join(String group, String member) {
        groups.computeIfAbsent(group, k -> new HashSet<>()).add(member);
    }

    public boolean member(String group, String name) {
        return groups.getOrDefault(group, Set.of()).contains(name);
    }
}
