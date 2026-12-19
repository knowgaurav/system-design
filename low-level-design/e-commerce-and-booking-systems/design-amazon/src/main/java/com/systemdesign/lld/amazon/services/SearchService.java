package com.systemdesign.lld.amazon.services;

import com.systemdesign.lld.amazon.OnlineShoppingSystem;

import java.util.List;

public record SearchService(OnlineShoppingSystem shop) {
    public List<String> search(String q, int n) {
        return shop.search(q).stream().limit(n).toList();
    }
}
