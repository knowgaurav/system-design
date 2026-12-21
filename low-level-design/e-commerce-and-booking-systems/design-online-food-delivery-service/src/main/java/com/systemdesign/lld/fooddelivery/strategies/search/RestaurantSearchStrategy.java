package com.systemdesign.lld.fooddelivery.strategies.search;

import com.systemdesign.lld.fooddelivery.models.Restaurant;

import java.util.Locale;

@FunctionalInterface
public interface RestaurantSearchStrategy {
    boolean matches(Restaurant restaurant, String query);

    RestaurantSearchStrategy BY_NAME =
            (restaurant, query) ->
                    restaurant
                            .name()
                            .toLowerCase(Locale.ROOT)
                            .contains(query.toLowerCase(Locale.ROOT));
}
