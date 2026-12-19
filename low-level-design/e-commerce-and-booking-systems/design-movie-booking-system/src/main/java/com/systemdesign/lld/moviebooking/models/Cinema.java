package com.systemdesign.lld.moviebooking.models;

import java.util.List;

public record Cinema(String name, City city, List<Screen> screens) {
    public Cinema {
        screens = List.copyOf(screens);
    }
}
