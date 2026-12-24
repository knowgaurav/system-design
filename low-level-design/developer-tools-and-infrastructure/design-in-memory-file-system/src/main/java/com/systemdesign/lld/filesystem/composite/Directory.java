package com.systemdesign.lld.filesystem.composite;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class Directory extends FileSystemNode {
    private final Map<String, FileSystemNode> entries = new TreeMap<>();

    public Directory(String owner) {
        super(owner);
    }

    public FileSystemNode get(String name) {
        return entries.get(name);
    }

    public List<String> names() {
        return List.copyOf(entries.keySet());
    }

    public void put(String name, FileSystemNode node) {
        if (entries.putIfAbsent(name, node) != null) {
            throw new IllegalArgumentException("Name taken");
        }
    }

    public FileSystemNode remove(String name) {
        return entries.remove(name);
    }

    public boolean contains(Directory node) {
        return this == node
                || entries.values().stream()
                        .anyMatch(n -> n instanceof Directory d && d.contains(node));
    }
}
