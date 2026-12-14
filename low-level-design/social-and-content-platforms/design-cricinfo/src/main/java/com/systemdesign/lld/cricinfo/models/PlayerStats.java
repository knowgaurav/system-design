package com.systemdesign.lld.cricinfo;

class PlayerStats {
    private int runs;
    private int ballsPlayed;
    private int wickets;
    private int runsConceded;
    private int ballsBowled;

    public PlayerStats() {
        runs = 0;
        ballsPlayed = 0;
        wickets = 0;
        runsConceded = 0;
        ballsBowled = 0;
    }

    public void updateRuns(int runScored) {
        runs += runScored;
    }

    public void incrementBallsPlayed() {
        ballsPlayed += 1;
    }

    public void incrementWickets() {
        wickets += 1;
    }

    public void addWickets(int count) {
        wickets += count;
    }

    public void addRunsConceded(int runs) {
        runsConceded += runs;
    }

    public void incrementBallsBowled() {
        ballsBowled += 1;
    }

    @Override
    public String toString() {
        return "Runs: " + runs + ", Balls Played: " + ballsPlayed + ", Wickets: " + wickets + ", Runs Conceded: " + runsConceded + ", Balls Bowled: " + ballsBowled;
    }

    public int getRuns() { return runs; }
    public int getBallsPlayed() { return ballsPlayed; }
    public int getWickets() { return wickets; }
    public int getRunsConceded() { return runsConceded; }
    public int getBallsBowled() { return ballsBowled; }
}
