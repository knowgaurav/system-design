package com.systemdesign.lld.cricinfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Innings {
    private final Team battingTeam;
    private final Team bowlingTeam;
    private int score;
    private int wickets;
    private final List<Ball> balls;
    private final Map<Player, PlayerStats> playerStats;

    public Innings(Team battingTeam, Team bowlingTeam) {
        this.battingTeam = battingTeam;
        this.bowlingTeam = bowlingTeam;
        this.score = 0;
        this.wickets = 0;
        this.balls = new ArrayList<>();
        this.playerStats = new HashMap<>();
        for(Player player: battingTeam.getPlayers()) {
            playerStats.put(player, new PlayerStats());
        }
        for(Player player: bowlingTeam.getPlayers()) {
            playerStats.put(player, new PlayerStats());
        }
    }

    public void addBall(Ball ball) {
        balls.add(ball);
        int runsScored = ball.getRunsScored();
        this.score += runsScored;
        ExtraType extra = ball.getExtraType();
        if (extra == ExtraType.WIDE || extra == ExtraType.NO_BALL) {
            this.score += 1;
        }
        if (extra == ExtraType.NO_BALL) {

            playerStats.get(ball.getFacedBy()).updateRuns(runsScored);
        } else if (extra == ExtraType.BYE || extra == ExtraType.LEG_BYE) {

            playerStats.get(ball.getFacedBy()).incrementBallsPlayed();
        } else if (extra == null) {
            playerStats.get(ball.getFacedBy()).updateRuns(runsScored);
            playerStats.get(ball.getFacedBy()).incrementBallsPlayed();
        }
        PlayerStats bowlerStats = playerStats.get(ball.getBowledBy());
        if (extra != ExtraType.WIDE && extra != ExtraType.NO_BALL) {
            bowlerStats.incrementBallsBowled();
        }
        int conceded = ((extra == ExtraType.WIDE || extra == ExtraType.NO_BALL) ? 1 : 0)
                + ((extra == ExtraType.BYE || extra == ExtraType.LEG_BYE) ? 0 : runsScored);
        bowlerStats.addRunsConceded(conceded);
        if (ball.isWicket()) {
            this.wickets++;
            bowlerStats.incrementWickets();
        }
    }

    public void printPlayerStats() {
        for (Map.Entry<Player, PlayerStats> entry : playerStats.entrySet()) {
            Player player = entry.getKey();
            PlayerStats stats = entry.getValue();

            if (stats.getBallsPlayed() > 0 || stats.getWickets() > 0) {
                System.out.println("Player: " + player.getName() + " - Stats: " + stats);
            }
        }
    }

    public double getOvers() {
        int validBalls = (int) balls.stream()
                .filter(b -> b.getExtraType() != ExtraType.WIDE && b.getExtraType() != ExtraType.NO_BALL)
                .count();

        int completedOvers = validBalls / 6;
        int ballsInCurrentOver = validBalls % 6;

        return completedOvers + (ballsInCurrentOver / 10.0);
    }

    public Team getBattingTeam() { return battingTeam; }
    public Team getBowlingTeam() { return bowlingTeam; }
    public int getScore() { return score; }
    public int getWickets() { return wickets; }
    public List<Ball> getBalls() { return balls; }
    public Map<Player, PlayerStats> getPlayerStats() { return playerStats; }
}
