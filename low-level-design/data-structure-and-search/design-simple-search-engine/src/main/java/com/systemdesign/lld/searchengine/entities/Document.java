package com.systemdesign.lld.searchengine.entities;

import java.util.List;

public record Document(String id, String title, List<String> heading, List<String> body) {
    public int length() {
        return heading.size() + body.size();
    }
}
