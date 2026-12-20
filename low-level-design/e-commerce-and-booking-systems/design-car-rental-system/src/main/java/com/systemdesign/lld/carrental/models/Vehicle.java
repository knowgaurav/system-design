package com.systemdesign.lld.carrental.models;

import com.systemdesign.lld.carrental.enums.VehicleStatus;
import com.systemdesign.lld.carrental.enums.VehicleType;

public record Vehicle(String id, VehicleType type, VehicleStatus status) {}
