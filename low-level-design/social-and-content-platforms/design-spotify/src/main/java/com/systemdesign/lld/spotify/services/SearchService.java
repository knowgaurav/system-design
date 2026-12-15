package com.systemdesign.lld.spotify.services;

import com.systemdesign.lld.spotify.models.Playable;
import com.systemdesign.lld.spotify.models.Song;

import java.util.List;
import java.util.Locale;

public final class SearchService {
    public List<Song> search(Playable library, String text) {
        return library.songs().stream()
                .filter(
                        s ->
                                (s.artist() + " " + s.title())
                                        .toLowerCase(Locale.ROOT)
                                        .contains(text.toLowerCase(Locale.ROOT)))
                .toList();
    }
}
