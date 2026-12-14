package com.systemdesign.lld.cricinfo.models;

public record Innings(String team, int runs, int wickets, int balls) {
    public String overs() {
        return balls / 6 + "." + balls % 6;
    }
}
