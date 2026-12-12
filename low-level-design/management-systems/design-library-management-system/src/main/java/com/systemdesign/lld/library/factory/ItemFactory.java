package com.systemdesign.lld.library.factory;

import com.systemdesign.lld.library.entities.BookCopy;
import com.systemdesign.lld.library.entities.LibraryItem;
import com.systemdesign.lld.library.entities.Magazine;

import java.time.YearMonth;

public final class ItemFactory {
    private ItemFactory() {}

    public static BookCopy magazine(
            String barcode, String title, YearMonth issue, String publisher) {
        return new BookCopy(barcode, title + " (" + issue + ")", publisher);
    }

    public static BookCopy book(String barcode, String title, String author) {
        return new BookCopy(barcode, title, author);
    }

    public static BookCopy copy(String barcode, LibraryItem item) {
        return item instanceof Magazine magazine
                ? magazine(barcode, magazine.title(), magazine.issue(), magazine.author())
                : book(barcode, item.title(), item.author());
    }
}
