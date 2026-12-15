package com.systemdesign.lld.spotify.strategies.recommendation;

import com.systemdesign.lld.spotify.models.Song;

import java.util.List;
import java.util.Map;

@FunctionalInterface
public interface recommendation {
    List<Song> recommend(Song seed, List<Song> catalog, Map<String, Integer> history);
}
