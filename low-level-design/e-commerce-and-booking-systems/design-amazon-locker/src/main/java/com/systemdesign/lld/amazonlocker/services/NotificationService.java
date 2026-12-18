package com.systemdesign.lld.amazonlocker;

interface NotificationService {
    void notifyCustomer(String orderId, String code, String lockerAddress, long expirationTime);
}
