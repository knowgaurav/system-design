package com.systemdesign.lld.amazonlocker.models;

import com.systemdesign.lld.amazonlocker.enums.LockerSize;
import com.systemdesign.lld.amazonlocker.enums.PackageStatus;

public record Package(String id, LockerSize size, PackageStatus status) {}
