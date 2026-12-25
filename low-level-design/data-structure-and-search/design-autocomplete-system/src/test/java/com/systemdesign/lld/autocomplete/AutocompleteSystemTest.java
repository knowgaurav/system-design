package com.systemdesign.lld.autocomplete;

import java.util.*;

public class AutocompleteSystemTest {
    public static void main(String[] args) throws Exception {
        if (!AutocompleteSystemTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var system = new AutocompleteSystem(new FrequencyBasedRanking(), 2);
        system.addWords(List.of("car", "Cat", "cat", "CART", "car", "car"));
        assert system.getSuggestions("CA").equals(List.of("car", "cat"));
        assert system.getSuggestions("z").isEmpty();
        System.out.println("Passed — Frequency ordering and missing prefix");
    }
}
