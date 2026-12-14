package com.systemdesign.lld.learning.repositories;

import com.systemdesign.lld.learning.entities.Enrollment;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class EnrollmentRepository {
    private final Map<Enrollment, Set<String>> entries = new ConcurrentHashMap<>();

    public void save(Enrollment key, Set<String> value) {
        entries.put(key, Set.copyOf(value));
    }

    public Optional<Set<String>> get(Enrollment key) {
        return Optional.ofNullable(entries.get(key));
    }
}
