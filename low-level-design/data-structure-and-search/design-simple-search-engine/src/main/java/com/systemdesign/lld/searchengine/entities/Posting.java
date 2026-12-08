package com.systemdesign.lld.searchengine.entities;

import java.util.Set;

public record Posting(String document, Set<Integer> positions) {
    public Posting {
        positions = Set.copyOf(positions);
    }

    public int frequency() {
        return positions.size();
    }
}
