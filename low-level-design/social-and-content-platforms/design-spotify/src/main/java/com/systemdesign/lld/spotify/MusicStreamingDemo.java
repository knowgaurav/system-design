package com.systemdesign.lld.spotify;

import com.systemdesign.lld.spotify.models.Playlist;
import com.systemdesign.lld.spotify.models.Song;

public final class MusicStreamingDemo {
    public static void main(String[] args) throws Exception {
        var mix = new Playlist("Sam");
        mix.invite("Sam", "Amy");
        mix.add("Amy", new Song("North", "Duo", 90));
        System.out.println(mix.songs());
    }
}
