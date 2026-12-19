package com.systemdesign.lld.moviebooking.models;

import com.systemdesign.lld.moviebooking.enums.PaymentStatus;

public record Payment(long amount, PaymentStatus status) {}
