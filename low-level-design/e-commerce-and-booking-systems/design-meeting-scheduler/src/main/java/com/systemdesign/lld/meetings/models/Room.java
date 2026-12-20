package com.systemdesign.lld.meetings.models;

import com.systemdesign.lld.meetings.enums.RoomType;

public record Room(String id, int capacity, RoomType type) {}
