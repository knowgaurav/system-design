package com.systemdesign.lld.cricinfo.repositories;

import com.systemdesign.lld.cricinfo.models.Match;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class MatchRepository {
    private final Map<String, Match> games = new ConcurrentHashMap<>();

    public void add(String id, Match match) {
        if (games.putIfAbsent(id, match) != null) {
            throw new IllegalArgumentException();
        }
    }

    public Match get(String id) {
        return Optional.ofNullable(games.get(id)).orElseThrow();
    }
}
