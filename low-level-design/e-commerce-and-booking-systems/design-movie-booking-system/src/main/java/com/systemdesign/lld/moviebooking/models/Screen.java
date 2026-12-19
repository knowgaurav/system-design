package com.systemdesign.lld.moviebooking.models;

import com.systemdesign.lld.moviebooking.enums.SeatType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record Screen(List<String> rows, int columns) {
    public Screen {
        rows = List.copyOf(rows);
        if (columns < 1
                || rows.isEmpty()
                || Set.copyOf(rows).size() != rows.size()
                || rows.stream().anyMatch(r -> !r.matches("[A-Z]+"))) {
            throw new IllegalArgumentException();
        }
    }

    public Set<String> codes() {
        var all = new HashSet<String>();
        for (String row : rows) {
            for (int i = 1; i <= columns; i++) {
                all.add(new Seat(row, i, SeatType.STANDARD).code());
            }
        }
        return Set.copyOf(all);
    }
}
