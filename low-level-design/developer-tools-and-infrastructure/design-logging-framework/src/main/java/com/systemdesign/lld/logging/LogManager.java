package com.systemdesign.lld.logging;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class LogManager {
    private static final LogManager INSTANCE = new LogManager();
    private final Map<String, Logger> loggers = new ConcurrentHashMap<>();
    private final AsyncLogProcessor processor;

    private LogManager() {
        this.processor = new AsyncLogProcessor();
    }

    public static LogManager getInstance() {
        return INSTANCE;
    }

    public Logger getLogger(String name) {
        return loggers.computeIfAbsent(name, Logger::new);
    }

    AsyncLogProcessor getProcessor() {
        return processor;
    }

    public void shutdown() {

        processor.stop();

        loggers.values().stream()
                .flatMap(logger -> logger.getAppenders().stream())
                .distinct()
                .forEach(LogAppender::close);
        System.out.println("Logging framework shut down gracefully.");
    }
}
