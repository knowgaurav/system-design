package com.systemdesign.lld.spotify;

import com.systemdesign.lld.spotify.enums.SubscriptionTier;
import com.systemdesign.lld.spotify.models.Playable;
import com.systemdesign.lld.spotify.models.Player;
import com.systemdesign.lld.spotify.models.Song;
import com.systemdesign.lld.spotify.models.User;
import com.systemdesign.lld.spotify.states.PlayerState;
import com.systemdesign.lld.spotify.strategies.playback.FreePlaybackStrategy;
import com.systemdesign.lld.spotify.strategies.playback.PlaybackStrategy;
import com.systemdesign.lld.spotify.strategies.playback.PremiumPlaybackStrategy;

public final class MusicStreamingSystem {
    private final Player player = new Player();
    private final PlaybackStrategy policy;
    private int skips;

    public MusicStreamingSystem(User user) {
        policy =
                user.tier() == SubscriptionTier.FREE
                        ? new FreePlaybackStrategy()
                        : new PremiumPlaybackStrategy();
    }

    public synchronized void play(Playable item) {
        player.radio(new Song("seed", "system", 1), item.songs(), (seed, songs, h) -> songs);
    }

    public synchronized boolean skip() {
        if (player.current().isEmpty() || !policy.maySkip(skips)) {
            return false;
        }
        player.skip();
        skips++;
        return true;
    }

    public PlayerState state() {
        return player.state();
    }
}
