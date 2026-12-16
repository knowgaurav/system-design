package com.systemdesign.lld.pubsub.entities;

public record Message(String topic, String key, String text) {}
