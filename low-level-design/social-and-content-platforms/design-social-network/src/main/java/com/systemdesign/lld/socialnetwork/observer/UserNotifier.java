package com.systemdesign.lld.socialnetwork.observer;

import com.systemdesign.lld.socialnetwork.entities.Post;

import java.util.Objects;
import java.util.function.Consumer;

public final class UserNotifier implements PostObserver {
    private final Consumer<Post> sink;

    public UserNotifier(Consumer<Post> sink) {
        this.sink = Objects.requireNonNull(sink);
    }

    public void onEvent(Post event) {
        sink.accept(event);
    }
}
