package com.systemdesign.lld.library;

import com.systemdesign.lld.library.entities.Book;
import com.systemdesign.lld.library.entities.BookCopy;
import com.systemdesign.lld.library.extensions.FinePolicy;
import com.systemdesign.lld.library.factory.ItemFactory;
import com.systemdesign.lld.library.strategy.SearchByAuthorStrategy;

import java.time.LocalDate;

public final class LibraryManagementDemo {
    public static void main(String[] args) throws Exception {
        var desk = new LibraryManagementSystem(7, 5, FinePolicy.daily(25));
        desk.add(new BookCopy("1", "Rivers", "Lee"));
        desk.borrow("1", "A", LocalDate.EPOCH);
        desk.hold("1", "B");
        System.out.println("Late fee = " + desk.checkIn("1", LocalDate.EPOCH.plusDays(10)));
        System.out.println(desk.borrow("1", "B", LocalDate.EPOCH.plusDays(10)));

        desk.add(ItemFactory.copy("02", new Book("Fields", "Lee")));
        System.out.println(desk.search(new SearchByAuthorStrategy(), "lee"));
    }
}
