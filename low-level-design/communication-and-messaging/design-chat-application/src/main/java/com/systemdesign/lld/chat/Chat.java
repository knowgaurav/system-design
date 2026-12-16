package com.systemdesign.lld.chat;

import com.systemdesign.lld.chat.entities.Message;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Two members form a direct chat. Larger rooms use the same per-member read cursors. */
public class Chat {
    private final Map<String, Integer> read = new HashMap<>();
    private final List<Message> history = new ArrayList<>();

    public Chat(Set<String> members) {
        if (members.size() < 2) {
            throw new IllegalArgumentException("Need two members");
        }
        Set.copyOf(members).forEach(user -> read.put(user, 0));
    }

    private int cursor(String user) {
        Integer index = read.get(user);
        if (index == null) {
            throw new IllegalArgumentException("Not a member");
        }
        return index;
    }

    public synchronized Message send(String user, String text) {
        cursor(user);
        if (text.isBlank()) {
            throw new IllegalArgumentException("Empty message");
        }
        Message message = new Message(history.size() + 1L, user, text);
        history.add(message);
        return message;
    }

    public synchronized List<Message> history(String user, int after, int limit) {
        cursor(user);
        if (after < 0 || after > history.size() || limit < 0) {
            throw new IllegalArgumentException("Invalid page");
        }
        return List.copyOf(history.subList(after, after + Math.min(history.size() - after, limit)));
    }

    public synchronized List<Message> readNew(String user) {
        var result =
                history(user, cursor(user), history.size()).stream()
                        .filter(m -> !m.sender().equals(user))
                        .toList();
        read.put(user, history.size());
        return result;
    }

    private final Map<String, Instant> typing = new TreeMap<>();
    private final Set<String> admins = new HashSet<>();

    protected synchronized void owner(String user) {
        cursor(user);
        admins.add(user);
    }

    protected synchronized void modify(String admin, String user, boolean add) {
        if (!admins.contains(admin) || admins.contains(user)) {
            throw new IllegalArgumentException("Forbidden");
        }
        if (add) {
            read.putIfAbsent(user, history.size());
        } else {
            read.remove(user);
            typing.remove(user);
        }
    }

    public synchronized void typing(String user, Instant now) {
        cursor(user);
        typing.put(user, now.plusSeconds(5));
    }

    public synchronized List<String> typingAt(String user, Instant now) {
        cursor(user);
        typing.values().removeIf(t -> !now.isBefore(t));
        return typing.keySet().stream().filter(s -> !s.equals(user)).toList();
    }

    public synchronized List<String> receipts(String user, int sequence) {
        cursor(user);
        if (sequence < 1 || sequence > history.size()) {
            throw new IllegalArgumentException();
        }
        return read.keySet().stream()
                .filter(
                        u ->
                                read.get(u) >= sequence
                                        && !history.get(sequence - 1).sender().equals(u))
                .sorted()
                .toList();
    }
}
