package com.systemdesign.lld.learning;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class UserRepository {
    private final Map<String, User> users = new ConcurrentHashMap<>();

    public void save(User user) { users.put(user.getId(), user); }

    public User findById(String id) {
        return users.get(id);
    }
}
