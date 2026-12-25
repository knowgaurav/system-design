package com.systemdesign.lld.versioncontrol.filesystem;

import java.util.Map;

public record File(String name, String content) implements FileSystemNode {
    public Map<String, String> snapshot() {
        return Map.of(name, content);
    }
}
