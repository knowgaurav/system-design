package com.systemdesign.lld.pubsub.entities;

import java.util.function.Predicate;

public record Topic(String name) {
    public Predicate<Message> matching(Predicate<String> content) {
        return m -> m.topic().equals(name) && content.test(m.text());
    }
}
