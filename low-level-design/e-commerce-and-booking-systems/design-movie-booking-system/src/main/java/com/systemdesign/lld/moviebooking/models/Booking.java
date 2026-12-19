package com.systemdesign.lld.moviebooking.models;

import com.systemdesign.lld.moviebooking.extensions.Hold;

public record Booking(Hold hold, long price) {}
