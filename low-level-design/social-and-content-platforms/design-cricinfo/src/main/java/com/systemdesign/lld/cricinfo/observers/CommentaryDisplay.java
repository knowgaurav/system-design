package com.systemdesign.lld.cricinfo.observers;

import com.systemdesign.lld.cricinfo.models.Innings;

import java.util.List;
import java.util.function.Consumer;

public record CommentaryDisplay(Consumer<String> output) implements MatchObserver {
    public void update(String id, List<Innings> scores) {
        output.accept(id + " " + scores.getLast().overs());
    }
}
