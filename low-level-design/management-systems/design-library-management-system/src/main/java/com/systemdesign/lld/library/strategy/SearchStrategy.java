package com.systemdesign.lld.library;

import java.util.List;

interface SearchStrategy {
    List<LibraryItem> search(String query, List<LibraryItem> items);
}
