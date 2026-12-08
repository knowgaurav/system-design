package com.systemdesign.lld.searchengine;

import com.systemdesign.lld.searchengine.entities.Document;

import java.util.HashMap;
import java.util.Map;

public final class DocumentStore {
    private final Map<String, Document> docs = new HashMap<>();

    public void put(String id, Document doc) {
        docs.put(id, doc);
    }

    public Document remove(String id) {
        return docs.remove(id);
    }

    public Document get(String id) {
        return docs.get(id);
    }

    public int size() {
        return docs.size();
    }
}
