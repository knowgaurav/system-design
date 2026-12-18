package com.systemdesign.lld.amazonlocker.services;

import com.systemdesign.lld.amazonlocker.models.LockerCode;

public final class ConsoleNotificationService implements NotificationService {
    public void send(String parcel, LockerCode code) {
        System.out.println(parcel + " ready in " + code.locker());
    }
}
