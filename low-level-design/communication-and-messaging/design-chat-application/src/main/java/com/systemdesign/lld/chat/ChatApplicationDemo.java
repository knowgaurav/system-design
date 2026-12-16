package com.systemdesign.lld.chat;

import java.util.Set;

public final class ChatApplicationDemo {
    public static void main(String[] args) throws Exception {
        var chat = new GroupChat("A", Set.of("A", "B"));
        chat.invite("A", "C");
        chat.send("A", "Welcome");
        chat.readNew("B");
        System.out.println(chat.receipts("A", 1));
    }
}
