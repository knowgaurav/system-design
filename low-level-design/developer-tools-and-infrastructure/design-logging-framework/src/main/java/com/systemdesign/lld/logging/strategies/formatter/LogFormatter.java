package com.systemdesign.lld.logging.strategies.formatter;

import com.systemdesign.lld.logging.entities.LogMessage;

@FunctionalInterface
public interface LogFormatter {
    String format(LogMessage event);

    static String quote(String input) {
        StringBuilder b = new StringBuilder();
        b.append((char) 34);
        for (char c : input.toCharArray()) {
            if (c == 34 || c == 92) {
                b.append((char) 92);
            }
            if (c < 32) {
                b.append((char) 92).append(String.format("u%04x", (int) c));
            } else {
                b.append(c);
            }
        }
        return b.append((char) 34).toString();
    }

    LogFormatter JSON =
            e ->
                    "{"
                            + quote("time")
                            + ":"
                            + quote(e.timestamp().toString())
                            + ","
                            + quote("level")
                            + ":"
                            + quote(e.level().name())
                            + ","
                            + quote("message")
                            + ":"
                            + quote(e.message())
                            + "}";
}
