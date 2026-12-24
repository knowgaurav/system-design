package com.systemdesign.lld.filesystem;

import com.systemdesign.lld.filesystem.composite.Directory;
import com.systemdesign.lld.filesystem.composite.File;
import com.systemdesign.lld.filesystem.composite.FileSystemNode;
import com.systemdesign.lld.filesystem.extensions.Link;
import com.systemdesign.lld.filesystem.strategy.IListingStrategy;
import com.systemdesign.lld.filesystem.strategy.SimpleListingStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public final class FileSystem {
    private final Directory root = new Directory("root");

    private static List<String> parts(String path) {
        if (path.equals("/")) {
            return List.of();
        }
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("Absolute path required");
        }
        List<String> names = List.of(path.substring(1).split("/", -1));
        for (String n : names) {
            if (n.isBlank() || n.equals(".") || n.equals("..")) {
                throw new IllegalArgumentException("Invalid path");
            }
        }
        return names;
    }

    private String leaf(String path) {
        var names = parts(path);
        if (names.isEmpty()) {
            throw new IllegalArgumentException("Root");
        }
        return names.getLast();
    }

    private Directory parent(String path, String user) {
        leaf(path);
        String parent = path.substring(0, path.lastIndexOf('/'));
        var node = lookup(parent.isEmpty() ? "/" : parent, user, 0);
        if (!(node instanceof Directory d)) {
            throw new IllegalArgumentException("Not a directory");
        }
        d.require(user, true);
        return d;
    }

    private FileSystemNode lookup(String path, String user, int depth) {
        if (depth > 32) {
            throw new IllegalStateException("Cyclic or excessive link depth");
        }
        FileSystemNode node = root;
        node.require(user, false);
        for (String name : parts(path)) {
            if (!(node instanceof Directory dir)) {
                throw new IllegalArgumentException("Not a directory");
            }
            node = dir.get(name);
            if (node == null) {
                throw new IllegalArgumentException("No entry " + name);
            }
            node.require(user, false);
            if (node instanceof Link link) {
                node = lookup(link.target(), user, depth + 1);
            }
        }
        return node;
    }

    public synchronized void mkdirs(String path) {
        mkdirs(path, "root");
    }

    public synchronized void mkdirs(String path, String user) {
        Directory dir = root;
        for (String part : parts(path)) {
            dir.require(user, false);
            var child = dir.get(part);
            if (child == null) {
                dir.require(user, true);
                child = new Directory(user);
                dir.put(part, child);
            }
            if (!(child instanceof Directory next)) {
                throw new IllegalArgumentException("Not a directory");
            }
            dir = next;
        }
    }

    public synchronized void permissions(String path, String user, boolean read, boolean write) {
        lookup(path, user, 0).permissions(user, read, write);
    }

    public synchronized void append(String path, String text) {
        append(path, text, "root");
    }

    public synchronized void append(String path, String text, String user) {
        Objects.requireNonNull(text);
        String name = leaf(path);
        var p = lookup(path.substring(0, Math.max(1, path.lastIndexOf('/'))), user, 0);
        if (!(p instanceof Directory dir)) {
            throw new IllegalArgumentException();
        }
        if (dir.get(name) == null) {
            dir.require(user, true);
            dir.put(name, new File(user));
        }
        var node = lookup(path, user, 0);
        if (!(node instanceof File file)) {
            throw new IllegalArgumentException("Not a file");
        }
        file.require(user, true);
        file.append(text);
    }

    public synchronized String read(String path) {
        return read(path, "root");
    }

    public synchronized String read(String path, String user) {
        if (!(lookup(path, user, 0) instanceof File file)) {
            throw new IllegalArgumentException("Not a file");
        }
        return file.text();
    }

    public synchronized void link(String path, String target, String user) {
        parts(target);
        parent(path, user).put(leaf(path), new Link(user, target));
    }

    public synchronized boolean delete(String path) {
        Directory dir = parent(path, "root");
        FileSystemNode n = dir.get(leaf(path));
        if (n instanceof Directory d && !d.names().isEmpty()) {
            throw new IllegalStateException("Not empty");
        }
        return dir.remove(leaf(path)) != null;
    }

    public synchronized void move(String from, String to, String user) {
        var src = parent(from, user);
        var dest = parent(to, user);
        var n = src.get(leaf(from));
        if (n == null || n instanceof Directory d && d.contains(dest)) {
            throw new IllegalArgumentException("Invalid move");
        }
        n.require(user, true);
        dest.put(leaf(to), n);
        src.remove(leaf(from));
    }

    public synchronized List<String> list(String path) {
        return list(path, "root", new SimpleListingStrategy());
    }

    public synchronized List<String> list(String path, String user, IListingStrategy style) {
        if (!(lookup(path, user, 0) instanceof Directory d)) {
            throw new IllegalArgumentException("Not a directory");
        }
        return d.names().stream().map(name -> style.describe(name, d.get(name))).toList();
    }

    public synchronized List<String> find(String path, String user, Pattern pattern) {
        var hits = new ArrayList<String>();
        collect(path, lookup(path, user, 0), user, pattern, hits);
        return List.copyOf(hits);
    }

    private void collect(
            String path, FileSystemNode node, String user, Pattern pattern, List<String> hits) {
        if (!(node instanceof Directory dir)) {
            return;
        }
        for (String name : dir.names()) {
            FileSystemNode child = dir.get(name);
            if (!child.allowed(user, false)) {
                continue;
            }
            String full = (path.equals("/") ? "" : path) + "/" + name;
            if (pattern.matcher(name).matches()) {
                hits.add(full);
            }
            collect(full, child, user, pattern, hits);
        }
    }
}
