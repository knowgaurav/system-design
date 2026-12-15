package com.systemdesign.lld.spotify;

import java.util.*;

public class MusicPlayerTest {
    public static void main(String[] args) throws Exception {
        if (!MusicPlayerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var list = new Playlist("Mix");
        var artist = new Artist("A", "Duo");
        var first = new Song("1", "West", artist, 120);
        var second = new Song("2", "East", artist, 90);
        list.addTrack(first);
        list.addTrack(second);
        assert list.getTracks().equals(List.of(first, second));
        System.out.println("Passed — Playlist order and track identity");
    }
}
