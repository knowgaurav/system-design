package com.systemdesign.lld.stockexchange.models;

public record Trade(long buyId, long sellId, long price, int quantity) {}
