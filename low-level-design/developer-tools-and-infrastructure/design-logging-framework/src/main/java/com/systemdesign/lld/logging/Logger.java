package com.systemdesign.lld.logging;

import com.systemdesign.lld.logging.entities.LogMessage;
import com.systemdesign.lld.logging.enums.LogLevel;
import com.systemdesign.lld.logging.strategies.appender.LogAppender;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/** Each output has its own severity threshold. Registration is infrequent. */
public final class Logger {
    private record Output(LogLevel minimum, LogAppender appender) {}

    private final List<Output> outputs = new CopyOnWriteArrayList<>();
    private final Clock clock;

    public Logger(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    public void add(LogLevel minimum, LogAppender appender) {
        outputs.add(new Output(Objects.requireNonNull(minimum), Objects.requireNonNull(appender)));
    }

    /** Evaluate the message once, only if an output accepts this level. */
    public void log(LogLevel level, Supplier<String> message) {
        LogMessage event = null;
        RuntimeException failure = null;
        for (Output output : outputs) {
            if (level.compareTo(output.minimum()) < 0) {
                continue;
            }
            if (event == null) {
                event = new LogMessage(clock.instant(), level, message.get());
            }
            try {
                synchronized (output.appender()) {
                    output.appender().append(event);
                }
            } catch (RuntimeException e) {
                if (failure == null) {
                    failure = new IllegalStateException("Log delivery failed");
                }
                failure.addSuppressed(e);
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
