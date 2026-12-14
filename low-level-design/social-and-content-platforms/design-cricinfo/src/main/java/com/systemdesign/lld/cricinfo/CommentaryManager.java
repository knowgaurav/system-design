package com.systemdesign.lld.cricinfo;

class CommentaryManager {
    private static volatile CommentaryManager instance;

    private CommentaryManager() {}

    public static CommentaryManager getInstance() {
        if (instance == null) {
            synchronized (CommentaryManager.class) {
                if (instance == null) {
                    instance = new CommentaryManager();
                }
            }
        }
        return instance;
    }

    public String generateCommentary(Ball ball) {
        String batsman = ball.getFacedBy() != null ? ball.getFacedBy().getName() : "";
        String bowler = ball.getBowledBy() != null ? ball.getBowledBy().getName() : "";
        if (ball.isWicket()) {
            switch (ball.getWicket().getWicketType()) {
                case BOWLED:     return bowler + " bowls " + batsman + ", the stumps are hit.";
                case CAUGHT:     return batsman + " caught off " + bowler + ".";
                case LBW:        return batsman + " given LBW off " + bowler + ".";
                case RUN_OUT:    return batsman + " is run out.";
                case STUMPED:    return batsman + " stumped off " + bowler + ".";
                case HIT_WICKET: return batsman + " is out, hit wicket.";
            }
        }
        if (ball.getExtraType() != null) {
            switch (ball.getExtraType()) {
                case WIDE:    return "Wide, one extra run.";
                case NO_BALL: return "No ball, " + bowler + " oversteps.";
                case BYE:     return "Byes taken.";
                case LEG_BYE: return "Leg byes taken.";
            }
        }
        int runs = ball.getRunsScored();
        if (runs == 0) return batsman + " defends, no run.";
        if (runs == 4) return "Four runs, " + batsman + " finds the boundary.";
        if (runs == 6) return "Six, " + batsman + " clears the ropes.";
        return batsman + " takes " + runs + (runs == 1 ? " run." : " runs.");
    }
}
