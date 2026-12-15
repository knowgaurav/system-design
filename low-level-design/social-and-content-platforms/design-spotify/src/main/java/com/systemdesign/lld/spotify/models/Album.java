package com.systemdesign.lld.spotify.models;

import java.util.List;

public record Album(String title, List<Song> songs) implements Playable {
    public Album {
        songs = List.copyOf(songs);
    }
}
