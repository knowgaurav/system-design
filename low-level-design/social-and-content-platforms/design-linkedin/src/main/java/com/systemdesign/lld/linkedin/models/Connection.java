package com.systemdesign.lld.linkedin.models;

import com.systemdesign.lld.linkedin.enums.ConnectionStatus;

public record Connection(String from, String to, ConnectionStatus status) {}
