package com.systemdesign.lld.urlshortener;

import java.util.*;

public class UrlShortenerTest {
    public static void main(String[] args) throws Exception {
        if (!UrlShortenerTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var generator = new Base62Strategy();
        var seen = new HashSet<String>();
        for (int i = 1; i <= 128; i++) {
            String key = generator.generateKey(i);
            assert !key.isBlank();
            assert seen.add(key);
        }
        System.out.println("Passed — Unique generated keys");
    }
}
