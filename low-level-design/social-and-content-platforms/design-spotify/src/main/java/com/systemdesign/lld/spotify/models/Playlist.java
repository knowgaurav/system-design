package com.systemdesign.lld.spotify.models;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Playlist implements Playable {
    private final String owner;
    private final Set<String> editors = new HashSet<>();
    private final List<Song> items = new ArrayList<>();

    public Playlist(String owner) {
        this.owner = owner;
        editors.add(owner);
    }

    public synchronized void invite(String actor, String editor) {
        if (!owner.equals(actor)) {
            throw new IllegalArgumentException();
        }
        editors.add(editor);
    }

    public synchronized void add(String actor, Playable item) {
        if (!editors.contains(actor)) {
            throw new IllegalArgumentException();
        }
        items.addAll(item.songs());
    }

    public synchronized List<Song> songs() {
        return List.copyOf(items);
    }
}
