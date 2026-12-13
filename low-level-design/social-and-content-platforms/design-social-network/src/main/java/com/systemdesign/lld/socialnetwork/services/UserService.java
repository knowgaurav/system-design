package com.systemdesign.lld.socialnetwork.services;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class UserService {
    private final Set<List<String>> invites = new HashSet<>();
    private final Set<Set<String>> connections = new HashSet<>();

    public synchronized void invite(String a, String b) {
        if (a.equals(b) || a.isBlank() || b.isBlank()) {
            throw new IllegalArgumentException();
        }
        invites.add(List.of(a, b));
    }

    public synchronized void accept(String b, String a) {
        if (!invites.remove(List.of(a, b))) {
            throw new IllegalStateException();
        }
        connections.add(Set.of(a, b));
        invites.remove(List.of(b, a));
    }

    public synchronized boolean connected(String a, String b) {
        return !a.equals(b) && connections.contains(Set.of(a, b));
    }
}
