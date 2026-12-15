package com.systemdesign.lld.spotify.models;

import com.systemdesign.lld.spotify.enums.SubscriptionTier;

public record User(String name, SubscriptionTier tier) {}
