package com.systemdesign.lld.amazonlocker.models;

import java.time.Instant;
import java.util.UUID;

public record LockerCode(String locker, String parcel, UUID code, Instant expires) {}
