package com.systemdesign.lld.cricinfo;

import com.systemdesign.lld.cricinfo.models.Ball;
import com.systemdesign.lld.cricinfo.models.Innings;
import com.systemdesign.lld.cricinfo.models.Match;
import com.systemdesign.lld.cricinfo.models.PlayerStats;
import com.systemdesign.lld.cricinfo.observers.MatchObserver;
import com.systemdesign.lld.cricinfo.repositories.MatchRepository;
import com.systemdesign.lld.cricinfo.strategy.MatchFormatStrategy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class CricInfoService {
    private final MatchRepository matches = new MatchRepository();
    private final CommentaryManager commentary = new CommentaryManager();
    private final Map<String, Integer> points = new TreeMap<>();
    private final Map<String, PlayerStats> stats = new HashMap<>();
    private final List<MatchObserver> listeners = new CopyOnWriteArrayList<>();

    public void observe(MatchObserver listener) {
        listeners.add(listener);
    }

    public synchronized void start(String id, String a, String b, MatchFormatStrategy format) {
        matches.add(id, new Match(a, b, format.overs()));
        points.putIfAbsent(a, 0);
        points.putIfAbsent(b, 0);
    }

    public void ball(String id, String batter, String bowler, Ball ball) {
        List<Innings> scores;
        synchronized (this) {
            var match = matches.get(id);
            match.record(ball);
            scores = match.scores();
            stats.merge(
                    batter, new PlayerStats(ball.legal() ? ball.runs() : 0, 0), PlayerStats::plus);
            stats.merge(bowler, new PlayerStats(0, ball.wicket() ? 1 : 0), PlayerStats::plus);
            commentary.append(
                    id,
                    bowler + " to " + batter + " " + ball.runs() + (ball.wicket() ? " OUT" : ""));
            match.result()
                    .ifPresent(
                            r -> {
                                for (var score : scores) {
                                    points.merge(
                                            score.team(),
                                            r.equals("Tie")
                                                    ? 1
                                                    : r.equals(score.team() + " wins") ? 2 : 0,
                                            Integer::sum);
                                }
                            });
        }
        for (var listener : listeners) {
            listener.update(id, scores);
        }
    }

    public synchronized PlayerStats career(String player) {
        return stats.getOrDefault(player, new PlayerStats(0, 0));
    }

    public synchronized Map<String, Integer> standings() {
        return Map.copyOf(points);
    }

    public List<String> feed(String id) {
        return commentary.read(id);
    }
}
