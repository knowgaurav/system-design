package com.systemdesign.lld.spotify.observer;

public interface Subject {
    void follow(ArtistObserver observer);

    void unfollow(ArtistObserver observer);
}
