package com.systemdesign.lld.cricinfo;

public class CricketMatchTest {
    public static void main(String[] args) throws Exception {
        if (!CricketMatchTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var stats = new PlayerStats();
        stats.updateRuns(4);
        stats.incrementBallsPlayed();
        stats.updateRuns(1);
        stats.incrementBallsPlayed();
        assert stats.getRuns() == 5;
        assert stats.getBallsPlayed() == 2;
        System.out.println("Passed — Batting totals across deliveries");
    }
}
