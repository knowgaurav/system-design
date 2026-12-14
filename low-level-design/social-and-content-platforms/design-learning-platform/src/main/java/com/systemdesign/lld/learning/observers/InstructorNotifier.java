package com.systemdesign.lld.learning.observers;

import java.util.function.Consumer;

public record InstructorNotifier(Consumer<String> channel) implements ProgressObserver {
    public void completed(String s, String c) {
        channel.accept(s + " completed " + c);
    }
}
