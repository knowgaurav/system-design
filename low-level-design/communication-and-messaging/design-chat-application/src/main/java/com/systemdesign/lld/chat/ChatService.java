package com.systemdesign.lld.chat;

import com.systemdesign.lld.chat.entities.User;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class ChatService {
    private final Map<Set<User>, OneToOneChat> direct = new ConcurrentHashMap<>();

    public OneToOneChat between(User a, User b) {
        return direct.computeIfAbsent(Set.of(a, b), k -> new OneToOneChat(a.id(), b.id()));
    }

    public GroupChat create(User owner, Set<User> members) {
        return new GroupChat(
                owner.id(), members.stream().map(User::id).collect(Collectors.toSet()));
    }
}
