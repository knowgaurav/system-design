package com.systemdesign.lld.linkedin.models;

import com.systemdesign.lld.linkedin.enums.NotificationType;

public record Notification(String recipient, NotificationType type, String actor) {}
