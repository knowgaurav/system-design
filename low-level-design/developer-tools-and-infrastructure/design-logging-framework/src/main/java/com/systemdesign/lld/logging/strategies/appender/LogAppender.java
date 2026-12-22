package com.systemdesign.lld.logging.strategies.appender;

import com.systemdesign.lld.logging.entities.LogMessage;

import java.util.regex.Pattern;

@FunctionalInterface
public interface LogAppender {
    void append(LogMessage event);

    static LogAppender filter(String expression, LogAppender sink) {
        Pattern pattern = Pattern.compile(expression);
        return event -> {
            if (pattern.matcher(event.message()).find()) {
                sink.append(event);
            }
        };
    }
}
