package com.systemdesign.lld.chat;

import java.util.Set;

public final class OneToOneChat extends Chat {
    public OneToOneChat(String a, String b) {
        super(Set.of(a, b));
    }
}
