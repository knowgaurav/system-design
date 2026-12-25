package com.systemdesign.lld.autocomplete.extensions.sharding;

import com.systemdesign.lld.autocomplete.builder.AutocompleteSystemBuilder;
import java.util.List;

/**
 * Demonstrates first-letter sharding and selective prefix cache invalidation
 * in {@link ShardedAutocomplete}.
 */
public class ShardedAutocompleteDemo {
    public static void main(String[] args) {
        ShardedAutocomplete shardedAutocomplete = new ShardedAutocomplete(
                () -> new AutocompleteSystemBuilder().withMaxSuggestions(3).build());
        List.of("car", "car", "cat", "dog", "door", "apple").forEach(shardedAutocomplete::addWord);

        System.out.println("=== Sharding with a top-K cache ===");
        System.out.println("Shards: " + shardedAutocomplete.getShardCount());
        System.out.println("ca -> " + shardedAutocomplete.getSuggestions("ca"));
        System.out.println("do -> " + shardedAutocomplete.getSuggestions("do"));
        printCacheState(shardedAutocomplete);

        System.out.println("Adding 'canada' three times");
        List.of("canada", "canada", "canada").forEach(shardedAutocomplete::addWord);
        printCacheState(shardedAutocomplete);
        System.out.println("ca -> " + shardedAutocomplete.getSuggestions("ca"));
    }

    private static void printCacheState(ShardedAutocomplete shardedAutocomplete) {
        System.out.printf("Cached: ca=%b, do=%b%n",
                shardedAutocomplete.isCached("ca"), shardedAutocomplete.isCached("do"));
    }
}
