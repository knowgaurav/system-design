package com.systemdesign.lld.stockexchange;

public class OrderBookTest {
    public static void main(String[] args) throws Exception {
        if (!OrderBookTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var account = new Account(100);
        account.debit(70);
        account.addStock("X", 3);
        account.removeStock("X", 2);
        assert account.getBalance() == 30;
        assert account.getPortfolio().get("X") == 1;
        System.out.println("Passed — Debit limits and holdings");
    }
}
