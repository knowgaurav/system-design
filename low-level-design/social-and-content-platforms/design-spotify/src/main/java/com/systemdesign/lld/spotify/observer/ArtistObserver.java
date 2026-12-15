package com.systemdesign.lld.spotify.observer;

import com.systemdesign.lld.spotify.models.Song;

@FunctionalInterface
public interface ArtistObserver {
    void released(Song song);
}
