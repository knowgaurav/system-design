package com.systemdesign.lld.amazonlocker.models;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;
import com.systemdesign.lld.amazonlocker.enums.LockerStatus;

public record Locker(String id, LockerSize size, LockerStatus status) {}
