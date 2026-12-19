package com.systemdesign.lld.moviebooking;

import com.systemdesign.lld.moviebooking.models.Movie;
import com.systemdesign.lld.moviebooking.models.Show;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MovieBookingService {
    private final Map<Movie, List<Show>> catalog = new HashMap<>();

    public synchronized void add(Movie movie, Show show) {
        catalog.computeIfAbsent(movie, k -> new ArrayList<>()).add(show);
    }

    public synchronized List<Show> upcoming(Movie movie, Instant now) {
        return catalog.getOrDefault(movie, List.of()).stream()
                .filter(s -> s.start().isAfter(now))
                .sorted(Comparator.comparing(Show::start))
                .toList();
    }
}
