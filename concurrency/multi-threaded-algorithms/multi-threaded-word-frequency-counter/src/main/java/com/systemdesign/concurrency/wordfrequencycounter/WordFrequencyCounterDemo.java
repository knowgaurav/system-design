package com.systemdesign.concurrency.wordfrequencycounter;

import java.util.TreeMap;

public final class WordFrequencyCounterDemo {
    public static void main(String[] args) throws Exception {
        var counts = new WordFrequencyCounter().countWords("Code once, review twice. Code twice!", 3);
        System.out.println(new TreeMap<>(counts));
    }
}
