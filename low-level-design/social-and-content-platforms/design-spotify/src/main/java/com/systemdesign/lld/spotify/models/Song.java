package com.systemdesign.lld.spotify.models;

import java.util.List;

public record Song(String title, String artist, int seconds) implements Playable {
    public Song {
        if (title.isBlank() || artist.isBlank() || seconds <= 0) {
            throw new IllegalArgumentException("Invalid track");
        }
    }

    public List<Song> songs() {
        return List.of(this);
    }
}
