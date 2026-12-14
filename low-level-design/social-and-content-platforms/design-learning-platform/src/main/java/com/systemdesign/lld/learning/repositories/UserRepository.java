package com.systemdesign.lld.learning.repositories;

import com.systemdesign.lld.learning.entities.User;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class UserRepository {
    private final Map<String, User> entries = new ConcurrentHashMap<>();

    public void save(String key, User value) {
        entries.put(key, value);
    }

    public Optional<User> get(String key) {
        return Optional.ofNullable(entries.get(key));
    }
}
