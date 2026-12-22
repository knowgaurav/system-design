package com.systemdesign.lld.logging.extensions;

import com.systemdesign.lld.logging.entities.LogMessage;
import com.systemdesign.lld.logging.strategies.appender.LogAppender;
import com.systemdesign.lld.logging.strategies.formatter.LogFormatter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;

public final class RotatingFile implements LogAppender {
    private final Path dir;
    private final long max;
    private final Duration interval;
    private final LogFormatter format;
    private Instant deadline;
    private Path active;
    private long bytes;
    private int count;

    public RotatingFile(Path dir, long max, Duration interval, LogFormatter format) {
        if (max < 1 || !interval.isPositive()) {
            throw new IllegalArgumentException();
        }
        this.dir = dir;
        this.max = max;
        this.interval = interval;
        this.format = format;
    }

    public synchronized void append(LogMessage event) {
        byte[] line = (format.format(event) + "\n").getBytes(StandardCharsets.UTF_8);
        try {
            if (active == null
                    || !event.timestamp().isBefore(deadline)
                    || bytes + line.length > max) {
                Files.createDirectories(dir);
                Path next;
                do {
                    next = dir.resolve("part-" + (++count) + ".log");
                } while (Files.exists(next));
                Files.createFile(next);
                active = next;
                bytes = 0;
                deadline = event.timestamp().plus(interval);
            }
            Files.write(active, line, StandardOpenOption.APPEND);
            bytes += line.length;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
