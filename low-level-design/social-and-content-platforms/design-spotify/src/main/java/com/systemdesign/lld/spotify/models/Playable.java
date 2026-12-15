package com.systemdesign.lld.spotify.models;

import java.util.List;

@FunctionalInterface
public interface Playable {
    List<Song> songs();
}
