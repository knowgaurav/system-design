package com.systemdesign.lld.carrental.models;

import com.systemdesign.lld.carrental.enums.EquipmentType;

public record Equipment(EquipmentType type, int daily) {}
