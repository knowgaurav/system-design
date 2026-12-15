package com.systemdesign.lld.linkedin.services;

import com.systemdesign.lld.linkedin.LinkedInSystem;
import com.systemdesign.lld.linkedin.enums.ConnectionStatus;
import com.systemdesign.lld.linkedin.models.Connection;

public record ConnectionService(LinkedInSystem site) {
    public Connection connect(String from, String to) {
        site.invite(from, to);
        return new Connection(from, to, ConnectionStatus.PENDING);
    }

    public Connection accept(Connection c) {
        site.accept(c.to(), c.from());
        return new Connection(c.from(), c.to(), ConnectionStatus.ACCEPTED);
    }
}
