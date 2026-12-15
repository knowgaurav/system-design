package com.systemdesign.lld.spotify.models;

import com.systemdesign.lld.spotify.observer.ArtistObserver;
import com.systemdesign.lld.spotify.observer.Subject;

import java.util.Set;

public final class Artist implements Subject {
    private final Set<ArtistObserver> fans = new java.util.concurrent.CopyOnWriteArraySet<>();

    public void follow(ArtistObserver o) {
        fans.add(o);
    }

    public void unfollow(ArtistObserver o) {
        fans.remove(o);
    }

    public void release(Song song) {
        fans.forEach(o -> o.released(song));
    }
}
