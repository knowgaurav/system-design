package com.systemdesign.lld.logging.entities;

import com.systemdesign.lld.logging.enums.LogLevel;

import java.time.Instant;

public record LogMessage(Instant timestamp, LogLevel level, String message) {}
