package com.systemdesign.lld.cricinfo.models;

import com.systemdesign.lld.cricinfo.enums.MatchStatus;
import com.systemdesign.lld.cricinfo.states.FinishedState;
import com.systemdesign.lld.cricinfo.states.InBreakState;
import com.systemdesign.lld.cricinfo.states.LiveState;
import com.systemdesign.lld.cricinfo.states.MatchState;
import com.systemdesign.lld.cricinfo.states.ScheduledState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Two limited-overs innings with an append-only, ball-by-ball scorecard. */
public final class Match {
    private final String first, second;
    private final int limit;
    private final List<Ball> commentary = new ArrayList<>();
    private Innings current, opening;
    private String result;

    public Match(String first, String second, int overs) {
        if (first.isBlank() || second.isBlank() || first.equals(second) || overs < 1) {
            throw new IllegalArgumentException("Invalid match");
        }
        this.first = first;
        this.second = second;
        limit = Math.multiplyExact(overs, 6);
        current = new Innings(first, 0, 0, 0);
    }

    public synchronized void record(Ball delivery) {
        if (result != null) {
            throw new IllegalStateException("Match finished");
        }
        current =
                new Innings(
                        current.team(),
                        Math.addExact(current.runs(), delivery.runs()),
                        current.wickets() + (delivery.wicket() ? 1 : 0),
                        current.balls() + (delivery.legal() ? 1 : 0));
        commentary.add(delivery);
        boolean complete = current.wickets() == 10 || current.balls() == limit;
        if (opening != null && current.runs() > opening.runs()) {
            result = second + " wins";
        } else if (complete && opening == null) {
            opening = current;
            current = new Innings(second, 0, 0, 0);
        } else if (complete) {
            result = current.runs() == opening.runs() ? "Tie" : first + " wins";
        }
    }

    public synchronized List<Innings> scores() {
        return opening == null ? List.of(current) : List.of(opening, current);
    }

    public synchronized List<Ball> deliveries() {
        return List.copyOf(commentary);
    }

    public synchronized Optional<String> result() {
        return Optional.ofNullable(result);
    }

    public synchronized MatchState state() {
        if (result != null) {
            return new FinishedState();
        }
        if (commentary.isEmpty()) {
            return new ScheduledState();
        }
        if (opening != null && current.balls() == 0 && current.runs() == 0) {
            return new InBreakState();
        }
        return new LiveState();
    }

    public synchronized MatchStatus status() {
        var phase = state();
        if (phase instanceof ScheduledState) {
            return MatchStatus.SCHEDULED;
        }
        if (phase instanceof InBreakState) {
            return MatchStatus.BREAK;
        }
        return phase instanceof FinishedState ? MatchStatus.FINISHED : MatchStatus.LIVE;
    }
}
