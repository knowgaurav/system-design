package com.systemdesign.lld.ridehailing.models;

import com.systemdesign.lld.ridehailing.enums.DriverStatus;

public record Driver(String name, Location position, Vehicle vehicle, DriverStatus status)
        implements User {}
