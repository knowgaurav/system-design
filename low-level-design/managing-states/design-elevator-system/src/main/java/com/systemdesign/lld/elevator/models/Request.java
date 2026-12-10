package com.systemdesign.lld.elevator.models;

import com.systemdesign.lld.elevator.enums.RequestType;

public record Request(Floor floor, RequestType type) {}
