package com.systemdesign.lld.cricinfo.observers;

import com.systemdesign.lld.cricinfo.models.Innings;

import java.util.List;

@FunctionalInterface
public interface MatchObserver {
    void update(String id, List<Innings> scores);
}
