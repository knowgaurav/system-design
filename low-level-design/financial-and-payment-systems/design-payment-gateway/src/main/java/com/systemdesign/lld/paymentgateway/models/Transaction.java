package com.systemdesign.lld.paymentgateway.models;

public record Transaction(String key, long cents, String event) {}
