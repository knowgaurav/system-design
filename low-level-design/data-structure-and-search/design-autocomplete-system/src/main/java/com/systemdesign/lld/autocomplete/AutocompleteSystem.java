package com.systemdesign.lld.autocomplete;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.core.Trie;
import com.systemdesign.lld.autocomplete.core.TrieNode;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.util.List;
import java.util.Locale;

/**
 * Facade coordinating case-insensitive input normalization, {@link Trie} prefix lookup,
 * pluggable {@link RankingStrategy} ordering, and top-K truncation.
 */
public class AutocompleteSystem {
    private final Trie trie = new Trie();
    private final RankingStrategy rankingStrategy;
    private final int maxSuggestions;

    public AutocompleteSystem(RankingStrategy rankingStrategy, int maxSuggestions) {
        this.rankingStrategy = rankingStrategy;
        this.maxSuggestions = maxSuggestions;
    }

    /**
     * Normalizes and indexes a single non-blank word, incrementing its frequency if already present.
     */
    public void addWord(String word) {
        if (word.isBlank()) {
            throw new IllegalArgumentException("word must not be blank");
        }
        trie.insert(normalize(word));
    }

    /**
     * Bulk-inserts a list of words into the autocomplete index.
     */
    public void addWords(List<String> words) {
        words.forEach(this::addWord);
    }

    /**
     * Returns up to {@code maxSuggestions} ranked completions for {@code prefix},
     * or an empty list if no indexed word shares the prefix.
     */
    public List<String> getSuggestions(String prefix) {
        String normalizedPrefix = normalize(prefix);
        TrieNode prefixNode = trie.searchPrefix(normalizedPrefix);
        if (prefixNode == null) {
            return List.of();
        }
        List<Suggestion> matches = trie.collectSuggestions(prefixNode, normalizedPrefix);
        return rankingStrategy.rank(matches).stream()
                .limit(maxSuggestions)
                .map(Suggestion::getWord)
                .toList();
    }

    private static String normalize(String text) {
        // Locale.ROOT prevents locale-dependent case folding bugs (e.g., Turkish 'I').
        return text.toLowerCase(Locale.ROOT);
    }
}
