package com.systemdesign.lld.stackoverflow.entities;

import com.systemdesign.lld.stackoverflow.enums.EventType;

public record Event(String user, EventType type, int delta) {}
