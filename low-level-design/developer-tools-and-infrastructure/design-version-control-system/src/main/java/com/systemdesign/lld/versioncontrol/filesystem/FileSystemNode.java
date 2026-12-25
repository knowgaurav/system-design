package com.systemdesign.lld.versioncontrol.filesystem;

import java.util.Map;

@FunctionalInterface
public interface FileSystemNode {
    String name();

    default Map<String, String> snapshot() {
        return Map.of();
    }
}
