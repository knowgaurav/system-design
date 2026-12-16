package com.systemdesign.lld.chat;

public class ChatRoomTest {
    public static void main(String[] args) throws Exception {
        if (!ChatRoomTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var service = new ChatService();
        var a = service.createUser("A");
        var b = service.createUser("B");
        var room = service.createOneToOneChat(a.getId(), b.getId());
        service.sendMessage(a.getId(), room.getId(), "Welcome");
        assert room.getMessages().size() == 1;
        assert room.getMembers().size() == 2;
        System.out.println("Passed — Direct message history");
    }
}
