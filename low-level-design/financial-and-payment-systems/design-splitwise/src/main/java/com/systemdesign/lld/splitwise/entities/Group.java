package com.systemdesign.lld.splitwise.entities;

import java.util.Set;

public record Group(String name, Set<String> users) {
    public Group {
        users = Set.copyOf(users);
    }
}
