package com.systemdesign.lld.searchengine;

import com.systemdesign.lld.searchengine.entities.Document;
import com.systemdesign.lld.searchengine.entities.InvertedIndex;
import com.systemdesign.lld.searchengine.entities.SearchResult;
import com.systemdesign.lld.searchengine.extensions.Hit;
import com.systemdesign.lld.searchengine.strategies.ranking.ScoreBasedRankingStrategy;
import com.systemdesign.lld.searchengine.strategies.ranking.ScoreThenAlphabeticalRankingStrategy;
import com.systemdesign.lld.searchengine.strategies.scoring.ScoringStrategy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SearchEngine {
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final DocumentStore documents = new DocumentStore();
    private final InvertedIndex index = new InvertedIndex();
    private long total;
    private final ScoringStrategy defaultScoring;
    private final int size;

    public SearchEngine() {
        this(ScoringStrategy.BM25, 10);
    }

    public SearchEngine(ScoringStrategy scoring, int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException();
        }
        this.size = pageSize;
        this.defaultScoring = Objects.requireNonNull(scoring);
    }

    public List<SearchResult> page(String query, int page) {
        return page(query, defaultScoring, page, size);
    }

    private static List<String> words(String text) {
        return Pattern.compile("[^\\p{L}\\p{N}]+")
                .splitAsStream(text.toLowerCase(Locale.ROOT))
                .filter(t -> !t.isEmpty())
                .toList();
    }

    public void index(String id, String text) {
        index(id, "", text);
    }

    public void index(String id, String title, String text) {
        if (id.isBlank()) {
            throw new IllegalArgumentException("Blank id");
        }
        var doc = new Document(id, title, words(title), words(text));
        lock.writeLock().lock();
        try {
            remove(id);
            documents.put(id, doc);
            total += doc.length();
            int position = 0;
            for (var field : List.of(doc.heading(), doc.body())) {
                for (String word : field) {
                    index.put(word, id, position++);
                }
                position++;
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean remove(String id) {
        lock.writeLock().lock();
        try {
            Document old = documents.remove(id);
            if (old == null) {
                return false;
            }
            total -= old.length();
            Set<String> terms = new HashSet<>(old.heading());
            terms.addAll(old.body());
            for (String t : terms) {
                var posting = index.get(t);
                posting.remove(id);
                if (posting.isEmpty()) {
                    index.remove(t);
                }
            }
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private Set<String> phrase(List<String> terms) {
        String first = terms.getFirst();
        var candidates = new HashSet<>(index.getOrDefault(first, Map.of()).keySet());
        candidates.removeIf(
                id ->
                        index.get(first).get(id).stream()
                                .noneMatch(
                                        start -> {
                                            for (int i = 1; i < terms.size(); i++) {
                                                if (!index.getOrDefault(terms.get(i), Map.of())
                                                        .getOrDefault(id, Set.of())
                                                        .contains(start + i)) {
                                                    return false;
                                                }
                                            }
                                            return true;
                                        }));
        return candidates;
    }

    private record Candidate(Document doc, List<ScoringStrategy.Stats> stats) {}

    private List<Candidate> snapshot(List<List<List<String>>> alternatives) {
        lock.readLock().lock();
        try {
            Map<String, Set<String>> matches = new HashMap<>();
            for (var group : alternatives) {
                Set<String> ids = null;
                Set<String> terms = new TreeSet<>();
                for (var clause : group) {
                    var found = phrase(clause);
                    terms.addAll(clause);
                    if (ids == null) {
                        ids = found;
                    } else {
                        ids.retainAll(found);
                    }
                }
                if (ids != null) {
                    for (String id : ids) {
                        matches.computeIfAbsent(id, k -> new TreeSet<>()).addAll(terms);
                    }
                }
            }
            var result = new ArrayList<Candidate>();
            matches.forEach(
                    (id, terms) -> {
                        var doc = documents.get(id);
                        var stats =
                                terms.stream()
                                        .map(
                                                t ->
                                                        new ScoringStrategy.Stats(
                                                                index.get(t).get(id).size(),
                                                                index.get(t).size(),
                                                                documents.size(),
                                                                doc.length(),
                                                                (double) total / documents.size(),
                                                                doc.heading().contains(t)))
                                        .toList();
                        result.add(new Candidate(doc, stats));
                    });
            return result;
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<SearchResult> rank(
            List<List<List<String>>> groups,
            ScoringStrategy scoring,
            Comparator<SearchResult> ties) {
        return snapshot(groups).stream()
                .map(
                        c ->
                                new SearchResult(
                                        c.doc.id(),
                                        c.doc.title(),
                                        c.stats.stream().mapToDouble(scoring::score).sum()))
                .sorted(
                        new ScoreBasedRankingStrategy()
                                .thenComparing(ties)
                                .thenComparing(SearchResult::id))
                .toList();
    }

    public List<Hit> search(String query, boolean all, int limit) {
        var terms = words(query).stream().distinct().map(List::of).toList();
        return rank(
                        all ? List.of(terms) : terms.stream().map(List::of).toList(),
                        ScoringStrategy.FREQUENCY,
                        Comparator.comparing(SearchResult::id))
                .stream()
                .limit(limit)
                .map(r -> new Hit(r.id(), (int) r.score()))
                .toList();
    }

    public List<SearchResult> page(String query, ScoringStrategy scoring, int page, int size) {
        if (page < 0 || size < 1) {
            throw new IllegalArgumentException("Invalid page");
        }
        var groups = new ArrayList<List<List<String>>>();
        var group = new ArrayList<List<String>>();
        Matcher tokens = Pattern.compile("\"([^\"]*)\"|([^\\s\"]+)|\"").matcher(query);
        boolean operand = true;
        while (tokens.find()) {
            String raw = tokens.group(2);
            if ("AND".equals(raw) || "OR".equals(raw)) {
                if (operand) {
                    throw new IllegalArgumentException("Missing operand");
                }
                if (raw.equals("OR")) {
                    groups.add(group);
                    group = new ArrayList<>();
                }
                operand = true;
            } else {
                if (!operand || tokens.group().equals("\"")) {
                    throw new IllegalArgumentException("Expected an operator or quoted phrase");
                }
                var term = words(raw == null ? tokens.group(1) : raw);
                if (term.isEmpty()) {
                    throw new IllegalArgumentException("Missing term");
                }
                group.add(term);
                operand = false;
            }
        }
        if (operand) {
            throw new IllegalArgumentException("Incomplete expression");
        }
        groups.add(group);
        return rank(groups, scoring, new ScoreThenAlphabeticalRankingStrategy()).stream()
                .skip((long) page * size)
                .limit(size)
                .toList();
    }
}
