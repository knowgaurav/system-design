package com.systemdesign.lld.chat.entities;

public record Message(long sequence, String sender, String text) {}
