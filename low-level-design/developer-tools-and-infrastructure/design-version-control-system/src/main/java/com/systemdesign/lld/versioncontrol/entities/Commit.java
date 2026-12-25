package com.systemdesign.lld.versioncontrol.entities;

import java.util.Map;

public record Commit(int id, int parent, String message, Map<String, String> files) {
    public Commit {
        files = Map.copyOf(files);
    }
}
