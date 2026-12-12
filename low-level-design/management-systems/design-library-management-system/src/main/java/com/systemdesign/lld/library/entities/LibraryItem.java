package com.systemdesign.lld.library.entities;

import com.systemdesign.lld.library.enums.ItemType;

public interface LibraryItem {
    String title();

    String author();

    ItemType type();
}
