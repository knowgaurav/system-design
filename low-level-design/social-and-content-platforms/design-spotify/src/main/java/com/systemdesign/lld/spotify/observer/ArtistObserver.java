package com.systemdesign.lld.spotify;

interface ArtistObserver {
    void update(Artist artist, Album newAlbum);
}
