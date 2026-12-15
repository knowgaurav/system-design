package com.systemdesign.lld.spotify.strategies.playback;

public final class PremiumPlaybackStrategy implements PlaybackStrategy {
    public boolean maySkip(int used) {
        return true;
    }
}
