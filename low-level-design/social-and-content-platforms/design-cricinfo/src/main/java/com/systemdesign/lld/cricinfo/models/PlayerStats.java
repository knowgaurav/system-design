package com.systemdesign.lld.cricinfo.models;

public record PlayerStats(int runs, int wickets) {
    public PlayerStats plus(PlayerStats other) {
        return new PlayerStats(runs + other.runs, wickets + other.wickets);
    }
}
