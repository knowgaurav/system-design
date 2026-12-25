package com.systemdesign.lld.autocomplete.extensions.sharding;

import com.systemdesign.lld.autocomplete.AutocompleteSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Partitions words across independent {@link AutocompleteSystem} shards keyed by first character,
 * fronted by a prefix-level top-K suggestion cache with targeted prefix invalidation on writes.
 */
public class ShardedAutocomplete {
    private final Map<Character, AutocompleteSystem> shardsByFirstLetter = new HashMap<>();
    private final Map<String, List<String>> topSuggestionsCache = new HashMap<>();
    private final Supplier<AutocompleteSystem> shardFactory;

    public ShardedAutocomplete(Supplier<AutocompleteSystem> shardFactory) {
        this.shardFactory = shardFactory;
    }

    /**
     * Routes {@code word} to its first-character shard and invalidates only cached prefixes of {@code word}.
     */
    public void addWord(String word) {
        String normalizedWord = normalize(word);
        shardsByFirstLetter
                .computeIfAbsent(normalizedWord.charAt(0), firstLetter -> shardFactory.get())
                .addWord(normalizedWord);
        // A new word can change the results of every cached prefix it starts with, and no others.
        topSuggestionsCache.keySet().removeIf(normalizedWord::startsWith);
    }

    /**
     * Returns cached top suggestions for {@code prefix}, populating from the matching shard on a miss.
     */
    public List<String> getSuggestions(String prefix) {
        return topSuggestionsCache.computeIfAbsent(normalize(prefix), this::fetchFromShard);
    }

    public int getShardCount() {
        return shardsByFirstLetter.size();
    }

    public boolean isCached(String prefix) {
        return topSuggestionsCache.containsKey(normalize(prefix));
    }

    private List<String> fetchFromShard(String prefix) {
        AutocompleteSystem shard = shardsByFirstLetter.get(prefix.charAt(0));
        return shard == null ? List.of() : shard.getSuggestions(prefix);
    }

    private static String normalize(String text) {
        if (text.isBlank()) {
            throw new IllegalArgumentException("text must not be blank");
        }
        return text.toLowerCase(Locale.ROOT);
    }
}
