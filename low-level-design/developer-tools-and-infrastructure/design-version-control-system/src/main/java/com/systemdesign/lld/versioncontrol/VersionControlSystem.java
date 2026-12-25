package com.systemdesign.lld.versioncontrol;

import com.systemdesign.lld.versioncontrol.entities.Commit;
import com.systemdesign.lld.versioncontrol.extensions.Change;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** A local snapshot model. Branch names point at immutable revisions. */
public final class VersionControlSystem {
    private final List<Commit> revisions = new ArrayList<>();
    private final Map<String, Integer> branches = new HashMap<>();
    private final Map<String, String> working = new HashMap<>();
    private String current = "main";

    public VersionControlSystem() {
        revisions.add(new Commit(0, -1, "Initial", Map.of()));
        branches.put(current, 0);
    }

    public synchronized Commit head() {
        return revisions.get(branches.get(current));
    }

    public synchronized void write(String path, String content) {
        if (path.isBlank()) {
            throw new IllegalArgumentException("Missing path");
        }
        working.put(path, Objects.requireNonNull(content));
    }

    public synchronized void remove(String path) {
        working.remove(path);
    }

    public synchronized boolean dirty() {
        return !working.equals(head().files());
    }

    public synchronized Commit commit(String message) {
        if (message.isBlank()) {
            throw new IllegalArgumentException("Missing message");
        }
        if (!dirty()) {
            throw new IllegalStateException("Nothing changed");
        }
        Commit revision = new Commit(revisions.size(), head().id(), message, working);
        revisions.add(revision);
        branches.put(current, revision.id());
        return revision;
    }

    public synchronized void branch(String name) {
        if (name.isBlank() || branches.putIfAbsent(name, head().id()) != null) {
            throw new IllegalArgumentException("Invalid branch");
        }
    }

    public synchronized void checkout(String name) {
        if (!branches.containsKey(name)) {
            throw new IllegalArgumentException("Unknown branch");
        }
        if (dirty()) {
            throw new IllegalStateException("Unsaved changes");
        }
        current = name;
        working.clear();
        working.putAll(head().files());
    }

    public synchronized List<Commit> history() {
        var log = new ArrayList<Commit>();
        for (int id = head().id(); id >= 0; id = revisions.get(id).parent()) {
            log.add(revisions.get(id));
        }
        return List.copyOf(log);
    }

    public synchronized List<String> diff(int a, int b) {
        var left = revisions.get(a).files();
        var right = revisions.get(b).files();
        var paths = new TreeSet<>(left.keySet());
        paths.addAll(right.keySet());
        return paths.stream().filter(p -> !Objects.equals(left.get(p), right.get(p))).toList();
    }

    private final Map<Integer, Integer> secondParent = new HashMap<>();
    private final Map<String, Integer> tags = new TreeMap<>();

    public synchronized Commit tag(String name) {
        if (name.isBlank() || tags.putIfAbsent(name, head().id()) != null) {
            throw new IllegalArgumentException("Invalid tag");
        }
        return head();
    }

    public synchronized Commit release(String name) {
        return revisions.get(Optional.ofNullable(tags.get(name)).orElseThrow());
    }

    public synchronized Commit commit(int expected, String path, String text, String message) {
        if (head().id() != expected || dirty()) {
            throw new IllegalStateException("Head advanced or edits pending");
        }
        if (message.isBlank()) {
            throw new IllegalArgumentException();
        }
        write(path, text);
        return commit(message);
    }

    private Set<Integer> ancestors(int tip) {
        var ids = new HashSet<Integer>();
        var todo = new ArrayDeque<Integer>();
        todo.add(tip);
        while (!todo.isEmpty()) {
            int id = todo.remove();
            if (id < 0 || !ids.add(id)) {
                continue;
            }
            todo.add(revisions.get(id).parent());
            if (secondParent.containsKey(id)) {
                todo.add(secondParent.get(id));
            }
        }
        return ids;
    }

    public synchronized List<String> merge(
            String source, Map<String, Optional<String>> resolutions) {
        if (dirty()) {
            throw new IllegalStateException("Local edits");
        }
        int theirs = Optional.ofNullable(branches.get(source)).orElseThrow();
        int ours = head().id();
        Set<Integer> local = ancestors(ours);
        if (local.contains(theirs)) {
            return List.of();
        }
        var remote = ancestors(theirs);
        local.retainAll(remote);
        int base = Collections.max(local);
        var merged = new HashMap<>(head().files());
        var conflicts = new ArrayList<String>();
        for (String file : diff(base, theirs)) {
            String before = revisions.get(base).files().get(file),
                    here = merged.get(file),
                    incoming = revisions.get(theirs).files().get(file);
            if (!Objects.equals(before, here) && !Objects.equals(here, incoming)) {
                if (!resolutions.containsKey(file)) {
                    conflicts.add(file);
                    continue;
                }
                incoming = resolutions.get(file).orElse(null);
            }
            if (incoming == null) {
                merged.remove(file);
            } else {
                merged.put(file, incoming);
            }
        }
        if (!conflicts.isEmpty()) {
            return List.copyOf(conflicts);
        }
        var revision = new Commit(revisions.size(), ours, "Merge " + source, merged);
        revisions.add(revision);
        secondParent.put(revision.id(), theirs);
        branches.put(current, revision.id());
        working.clear();
        working.putAll(merged);
        return List.of();
    }

    public synchronized List<Change> changes(int from, int to) {
        return diff(from, to).stream()
                .map(
                        path ->
                                new Change(
                                        path,
                                        revisions.get(from).files().get(path),
                                        revisions.get(to).files().get(path)))
                .toList();
    }
}
