package com.systemdesign.lld.spotify;

interface PlaybackStrategy {
    void play(Song song, Player player);

    static PlaybackStrategy getStrategy(SubscriptionTier tier, int songsPlayed) {
        return tier == SubscriptionTier.PREMIUM ? new PremiumPlaybackStrategy() : new FreePlaybackStrategy(songsPlayed);
    }
}
