package com.systemdesign.lld.searchengine.entities;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class InvertedIndex {
    private final Map<String, Map<String, Set<Integer>>> postings = new HashMap<>();

    public Map<String, Set<Integer>> get(String word) {
        return postings.get(word);
    }

    public Map<String, Set<Integer>> getOrDefault(String word, Map<String, Set<Integer>> other) {
        return postings.getOrDefault(word, other);
    }

    public void remove(String word) {
        postings.remove(word);
    }

    public void put(String term, String id, int position) {
        postings.computeIfAbsent(term, k -> new HashMap<>())
                .computeIfAbsent(id, k -> new HashSet<>())
                .add(position);
    }

    public List<Posting> lookup(String term) {
        return postings.getOrDefault(term, Map.of()).entrySet().stream()
                .map(e -> new Posting(e.getKey(), e.getValue()))
                .toList();
    }
}
