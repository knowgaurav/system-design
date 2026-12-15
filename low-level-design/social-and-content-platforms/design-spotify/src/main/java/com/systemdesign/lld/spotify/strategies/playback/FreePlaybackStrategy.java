package com.systemdesign.lld.spotify.strategies.playback;

public final class FreePlaybackStrategy implements PlaybackStrategy {
    public boolean maySkip(int used) {
        return used < 6;
    }
}
