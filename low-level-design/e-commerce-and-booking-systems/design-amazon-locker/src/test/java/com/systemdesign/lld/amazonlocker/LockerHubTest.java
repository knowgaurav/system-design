package com.systemdesign.lld.amazonlocker;

public class LockerHubTest {
    public static void main(String[] args) throws Exception {
        if (!LockerHubTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var locker = new Locker("L", LockerSize.SMALL);
        var parcel = new Package("P", "O", LockerSize.SMALL);
        locker.assignPackage(parcel, new LockerCode("123", "P", Long.MAX_VALUE));
        assert !locker.isAvailable() && locker.getCurrentPackage() == parcel;
        locker.releasePackage();
        assert locker.isAvailable();
        System.out.println("Passed — Locker assignment and release");
    }
}
