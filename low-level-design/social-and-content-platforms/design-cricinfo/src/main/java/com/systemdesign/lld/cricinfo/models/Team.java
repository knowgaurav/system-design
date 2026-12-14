package com.systemdesign.lld.cricinfo.models;

import java.util.List;

public record Team(String name, List<Player> players) {
    public Team {
        players = List.copyOf(players);
    }
}
