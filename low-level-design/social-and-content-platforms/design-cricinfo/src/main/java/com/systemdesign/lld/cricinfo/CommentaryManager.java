package com.systemdesign.lld.cricinfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CommentaryManager {
    private final Map<String, List<String>> lines = new HashMap<>();

    public synchronized void append(String match, String text) {
        lines.computeIfAbsent(match, k -> new ArrayList<>()).add(text);
    }

    public synchronized List<String> read(String match) {
        return List.copyOf(lines.getOrDefault(match, List.of()));
    }
}
