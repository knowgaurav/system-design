package com.systemdesign.lld.spotify.strategies.recommendation;

import com.systemdesign.lld.spotify.models.Song;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class SimpleRecommendationStrategy implements recommendation {
    public List<Song> recommend(Song seed, List<Song> catalog, Map<String, Integer> history) {
        return catalog.stream()
                .distinct()
                .filter(t -> !t.equals(seed))
                .sorted(
                        Comparator.<Song>comparingInt(t -> history.getOrDefault(t.artist(), 0))
                                .reversed()
                                .thenComparing(Song::title))
                .limit(20)
                .toList();
    }
}
