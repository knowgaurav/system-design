package com.systemdesign.lld.autocomplete.strategy;

import com.systemdesign.lld.autocomplete.core.Suggestion;
import java.util.List;

/**
 * Strategy interface for ordering matched autocomplete suggestions.
 * Keeps ranking rules (frequency, alphabetical, recency, personalization) decoupled from trie storage.
 */
public interface RankingStrategy {

    /**
     * Returns a new list containing {@code suggestions} sorted in display priority order.
     */
    List<Suggestion> rank(List<Suggestion> suggestions);
}
