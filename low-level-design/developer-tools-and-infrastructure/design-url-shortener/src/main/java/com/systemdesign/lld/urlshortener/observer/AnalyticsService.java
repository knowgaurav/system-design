package com.systemdesign.lld.urlshortener.observer;

import com.systemdesign.lld.urlshortener.extensions.Click;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AnalyticsService implements Observer {
    private final Map<String, List<Click>> data = new HashMap<>();

    public synchronized void onEvent(Click click) {
        data.computeIfAbsent(click.code(), k -> new ArrayList<>()).add(click);
    }

    public synchronized List<Click> clicks(String code) {
        return List.copyOf(data.getOrDefault(code, List.of()));
    }
}
