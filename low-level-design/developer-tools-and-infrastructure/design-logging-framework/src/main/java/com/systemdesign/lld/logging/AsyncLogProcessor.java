package com.systemdesign.lld.logging;

import com.systemdesign.lld.logging.entities.LogMessage;
import com.systemdesign.lld.logging.strategies.appender.LogAppender;

import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public final class AsyncLogProcessor implements LogAppender, AutoCloseable {
    private final BlockingQueue<Optional<LogMessage>> queue = new LinkedBlockingQueue<>();
    private final Thread worker;
    private boolean closed;
    private volatile RuntimeException failure;

    public AsyncLogProcessor(LogAppender sink) {
        worker =
                Thread.startVirtualThread(
                        () -> {
                            try {
                                while (true) {
                                    var next = queue.take();
                                    if (next.isEmpty()) {
                                        return;
                                    }
                                    try {
                                        sink.append(next.get());
                                    } catch (RuntimeException problem) {
                                        failure = problem;
                                    }
                                }
                            } catch (InterruptedException interrupted) {
                                Thread.currentThread().interrupt();
                                failure = new IllegalStateException(interrupted);
                            }
                        });
    }

    public synchronized void append(LogMessage event) {
        if (closed) {
            throw new IllegalStateException("Closed");
        }
        queue.add(Optional.of(event));
    }

    public void close() {
        synchronized (this) {
            if (!closed) {
                closed = true;
                queue.add(Optional.empty());
            }
        }
        try {
            worker.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        if (failure != null) {
            throw failure;
        }
    }
}
