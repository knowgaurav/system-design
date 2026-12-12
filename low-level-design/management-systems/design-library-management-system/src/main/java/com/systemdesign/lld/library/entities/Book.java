package com.systemdesign.lld.library.entities;

import com.systemdesign.lld.library.enums.ItemType;

public record Book(String title, String author) implements LibraryItem {
    public ItemType type() {
        return ItemType.BOOK;
    }
}
