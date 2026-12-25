package com.systemdesign.lld.versioncontrol.filesystem;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record Directory(String name, List<FileSystemNode> children) implements FileSystemNode {
    public Directory {
        children = List.copyOf(children);
    }

    public Map<String, String> snapshot() {
        var tree = new TreeMap<String, String>();
        for (var child : children) {
            child.snapshot()
                    .forEach(
                            (file, contents) -> {
                                if (tree.putIfAbsent(name + "/" + file, contents) != null) {
                                    throw new IllegalArgumentException("Duplicate path");
                                }
                            });
        }
        return Map.copyOf(tree);
    }
}
