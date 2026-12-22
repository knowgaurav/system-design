package com.systemdesign.lld.logging;

public class LoggerTest {
    public static void main(String[] args) throws Exception {
        if (!LoggerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var entry = new LogMessage(LogLevel.WARN, "Checkout", "Retry");
        var text = new SimpleTextFormatter().format(entry);
        assert text.contains("WARN");
        assert text.contains("Checkout: Retry");
        System.out.println("Passed — Rendered severity, logger and message");
    }
}
