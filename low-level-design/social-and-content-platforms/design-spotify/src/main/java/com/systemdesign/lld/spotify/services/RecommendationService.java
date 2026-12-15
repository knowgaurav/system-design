package com.systemdesign.lld.spotify.services;

import com.systemdesign.lld.spotify.models.Playable;
import com.systemdesign.lld.spotify.models.Player;
import com.systemdesign.lld.spotify.models.Song;
import com.systemdesign.lld.spotify.strategies.recommendation.recommendation;

public record RecommendationService(recommendation strategy) {
    public void start(Player player, Song seed, Playable library) {
        player.radio(seed, library.songs(), strategy);
    }
}
