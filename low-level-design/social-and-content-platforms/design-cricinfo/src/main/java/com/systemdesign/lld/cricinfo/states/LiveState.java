package com.systemdesign.lld.cricinfo;

class LiveState implements MatchState {
    @Override
    public void processBall(Match match, Ball ball) {

        Innings currentInnings = match.getCurrentInnings();
        currentInnings.addBall(ball);
        if (ball.getCommentary() == null) {
            ball.setCommentary(CommentaryManager.getInstance().generateCommentary(ball));
        }
        match.notifyObservers(ball);

        checkForMatchEnd(match);
    }

    private void checkForMatchEnd(Match match) {
        Innings currentInnings = match.getCurrentInnings();
        int inningsCount = match.getInnings().size();
        boolean isFinalInnings = (inningsCount == match.getFormatStrategy().getTotalInnings());

        int team1Total = 0, team2Total = 0;
        for (int i = 0; i < inningsCount; i++) {
            if (i % 2 == 0) team1Total += match.getInnings().get(i).getScore();
            else team2Total += match.getInnings().get(i).getScore();
        }
        boolean team1Batting = ((inningsCount - 1) % 2 == 0);
        int battingTotal = team1Batting ? team1Total : team2Total;
        int opponentTotal = team1Batting ? team2Total : team1Total;

        if (isFinalInnings && battingTotal > opponentTotal) {
            int wicketsRemaining = (currentInnings.getBattingTeam().getPlayers().size() - 1) - currentInnings.getWickets();
            declareWinner(match, currentInnings.getBattingTeam(), "won by " + wicketsRemaining + " wickets");
            return;
        }

        if (isInningsOver(match)) {
            if (isFinalInnings) {

                if (team1Total > team2Total) {
                    declareWinner(match, match.getTeam1(), "won by " + (team1Total - team2Total) + " runs");
                } else if (team2Total > team1Total) {

                    int wicketsRemaining = (currentInnings.getBattingTeam().getPlayers().size() - 1) - currentInnings.getWickets();
                    declareWinner(match, currentInnings.getBattingTeam(), "won by " + wicketsRemaining + " wickets");
                } else {
                    declareWinner(match, null, "Match Tied");
                }
            } else {

                System.out.println("End of the innings!");
                match.setState(new InBreakState());
                match.setCurrentStatus(MatchStatus.IN_BREAK);
                match.notifyObservers(null);
            }
        }
    }

    private void declareWinner(Match match, Team winningTeam, String message) {
        System.out.println("MATCH FINISHED!");
        match.setWinner(winningTeam);
        String resultMessage = (winningTeam != null) ? winningTeam.getName() + " " + message : message;
        match.setResultMessage(resultMessage);

        match.setState(new FinishedState());
        match.setCurrentStatus(MatchStatus.FINISHED);
        match.notifyObservers(null);
    }

    private boolean isInningsOver(Match match) {
        Innings currentInnings = match.getCurrentInnings();

        boolean allOut = currentInnings.getWickets() >= currentInnings.getBattingTeam().getPlayers().size() - 1;

        boolean oversFinished = (int) currentInnings.getOvers() >= match.getFormatStrategy().getTotalOvers();
        return allOut || oversFinished;
    }
}
