package com.systemdesign.lld.autocomplete.core;

/**
 * Immutable candidate returned from a trie lookup, pairing a matched word with its frequency weight.
 */
public class Suggestion {
    private final String word;
    private final int weight;

    public Suggestion(String word, int weight) {
        this.word = word;
        this.weight = weight;
    }

    public String getWord() {
        return word;
    }

    public int getWeight() {
        return weight;
    }
}
