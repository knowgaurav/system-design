package com.systemdesign.lld.spotify.models;

import com.systemdesign.lld.spotify.states.PausedState;
import com.systemdesign.lld.spotify.states.PlayerState;
import com.systemdesign.lld.spotify.states.PlayingState;
import com.systemdesign.lld.spotify.states.StoppedState;
import com.systemdesign.lld.spotify.strategies.recommendation.recommendation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Simulates playback using elapsed seconds supplied by the caller. */
public final class Player {
    private final Map<String, List<Song>> playlists = new HashMap<>();
    private final Deque<Song> queue = new ArrayDeque<>();
    private boolean paused = true;
    private int elapsed;

    public synchronized void add(String playlist, Song track) {
        Objects.requireNonNull(track);
        playlists.computeIfAbsent(playlist, k -> new ArrayList<>()).add(track);
    }

    public synchronized void play(String playlist) {
        var tracks = playlists.get(playlist);
        if (tracks == null) {
            throw new IllegalArgumentException("Unknown playlist");
        }
        queue.clear();
        queue.addAll(tracks);
        elapsed = 0;
        paused = false;
    }

    public synchronized void pause() {
        paused = true;
    }

    public synchronized void resume() {
        if (!queue.isEmpty()) {
            paused = false;
        }
    }

    public synchronized void skip() {
        queue.poll();
        elapsed = 0;
        if (queue.isEmpty()) {
            paused = true;
        }
    }

    public synchronized void advance(int seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("Negative time");
        }
        while (!paused && seconds > 0) {
            int delta = Math.min(seconds, queue.element().seconds() - elapsed);
            elapsed += delta;
            seconds -= delta;
            if (elapsed == queue.element().seconds()) {
                skip();
            }
        }
    }

    public synchronized Optional<Song> current() {
        return Optional.ofNullable(queue.peek());
    }

    public synchronized int elapsed() {
        return elapsed;
    }

    private final Map<String, Integer> listens = new HashMap<>();

    public synchronized void listen(String list) {
        play(list);
        listens.merge(queue.element().artist(), 1, Integer::sum);
    }

    public synchronized void radio(Song seed, List<Song> catalog, recommendation strategy) {
        var picks = strategy.recommend(seed, catalog, Map.copyOf(listens));
        queue.clear();
        queue.addAll(picks);
        elapsed = 0;
        paused = queue.isEmpty();
    }

    public synchronized PlayerState state() {
        if (queue.isEmpty()) {
            return new StoppedState();
        }
        return paused ? new PausedState() : new PlayingState();
    }
}
