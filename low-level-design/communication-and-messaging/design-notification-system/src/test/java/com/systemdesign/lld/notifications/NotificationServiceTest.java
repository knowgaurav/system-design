package com.systemdesign.lld.notifications;

public class NotificationServiceTest {
    public static void main(String[] args) throws Exception {
        if (!NotificationServiceTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var user = new Recipient("U", "a@example.test", "000", "token");
        var note = new Notification.Builder(user, NotificationType.EMAIL).message("Hello").build();
        assert note.getRecipient() == user;
        assert note.getType() == NotificationType.EMAIL;
        try {
            new Notification.Builder(user, NotificationType.SMS).build();
            throw new AssertionError("Missing message accepted");
        } catch (IllegalArgumentException expected) {
            assert expected.getMessage().contains("message");
        }
        System.out.println("Passed — Message validation and delivery type");
    }
}
