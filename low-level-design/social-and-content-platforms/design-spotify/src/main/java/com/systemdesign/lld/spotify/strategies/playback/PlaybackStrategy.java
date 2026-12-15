package com.systemdesign.lld.spotify.strategies.playback;

@FunctionalInterface
public interface PlaybackStrategy {
    boolean maySkip(int used);
}
