package com.systemdesign.lld.amazonlocker.services;

import com.systemdesign.lld.amazonlocker.models.LockerCode;

@FunctionalInterface
public interface NotificationService {
    void send(String parcel, LockerCode code);
}
