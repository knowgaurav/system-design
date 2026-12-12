package com.systemdesign.lld.library.entities;

import com.systemdesign.lld.library.enums.ItemType;

import java.time.YearMonth;

public record Magazine(String title, String author, YearMonth issue) implements LibraryItem {
    public ItemType type() {
        return ItemType.MAGAZINE;
    }
}
