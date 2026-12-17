package com.systemdesign.lld.splitwise;

import com.systemdesign.lld.splitwise.strategy.PercentageSplitStrategy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class SplitwiseDemo {
    public static void main(String[] args) throws Exception {
        var ledger = new BalanceSheet();
        ledger.convert("R", 500, new BigDecimal("1.20"), List.of("R", "S", "T"));
        System.out.println(ledger.plan());
        var shares = new PercentageSplitStrategy().shares(101, Map.of("R", 60L, "S", 40L));
        System.out.println(new TreeMap<>(shares));
    }
}
