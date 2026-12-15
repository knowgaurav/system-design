package com.systemdesign.lld.linkedin.services;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class SearchService {
    private SearchService() {}

    public static <T> List<T> find(Collection<T> data, String query, Function<T, String> field) {
        return data.stream()
                .filter(
                        t ->
                                field.apply(t)
                                        .toLowerCase(Locale.ROOT)
                                        .contains(query.toLowerCase(Locale.ROOT)))
                .toList();
    }
}
