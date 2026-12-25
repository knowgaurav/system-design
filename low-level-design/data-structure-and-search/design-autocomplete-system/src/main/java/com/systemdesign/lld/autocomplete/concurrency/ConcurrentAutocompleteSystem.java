package com.systemdesign.lld.autocomplete.concurrency;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import com.systemdesign.lld.autocomplete.strategy.RankingStrategy;
import java.util.List;
import java.util.Locale;

/**
 * Thread-safe autocomplete facade delegating storage to {@link ConcurrentTrie}.
 * Ranking and top-K truncation run outside the trie lock on the collected snapshot list.
 */
public class ConcurrentAutocompleteSystem {
    private final ConcurrentTrie concurrentTrie = new ConcurrentTrie();
    private final RankingStrategy rankingStrategy;
    private final int maxSuggestions;

    public ConcurrentAutocompleteSystem(RankingStrategy rankingStrategy, int maxSuggestions) {
        this.rankingStrategy = rankingStrategy;
        this.maxSuggestions = maxSuggestions;
    }

    /**
     * Thread-safely normalizes and inserts a non-blank word.
     */
    public void addWord(String word) {
        if (word.isBlank()) {
            throw new IllegalArgumentException("word must not be blank");
        }
        concurrentTrie.insert(word.toLowerCase(Locale.ROOT));
    }

    /**
     * Thread-safely fetches matching candidates for {@code prefix} and ranks them outside the lock.
     */
    public List<String> getSuggestions(String prefix) {
        List<Suggestion> matches = concurrentTrie.suggestionsFor(prefix.toLowerCase(Locale.ROOT));
        return rankingStrategy.rank(matches).stream()
                .limit(maxSuggestions)
                .map(Suggestion::getWord)
                .toList();
    }
}
