package com.systemdesign.lld.chat;

import java.util.Set;

public final class GroupChat extends Chat {
    public GroupChat(String admin, Set<String> members) {
        super(members);
        owner(admin);
    }

    public void invite(String admin, String user) {
        modify(admin, user, true);
    }

    public void remove(String admin, String user) {
        modify(admin, user, false);
    }
}
