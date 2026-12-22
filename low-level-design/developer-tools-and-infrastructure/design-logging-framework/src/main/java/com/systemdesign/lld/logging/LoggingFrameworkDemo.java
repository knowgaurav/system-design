package com.systemdesign.lld.logging;

import com.systemdesign.lld.logging.enums.LogLevel;
import com.systemdesign.lld.logging.strategies.appender.LogAppender;
import com.systemdesign.lld.logging.strategies.formatter.LogFormatter;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public final class LoggingFrameworkDemo {
    public static void main(String[] args) throws Exception {
        var logger = new Logger(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        try (var async =
                new AsyncLogProcessor(
                        event -> System.out.println(LogFormatter.JSON.format(event)))) {
            logger.add(LogLevel.INFO, LogAppender.filter("order", async));
            logger.log(LogLevel.INFO, () -> "order \"A\"");
        }
    }
}
