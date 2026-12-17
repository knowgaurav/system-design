package com.systemdesign.lld.splitwise;

import java.util.*;

public class SplitwiseTest {
    public static void main(String[] args) throws Exception {
        if (!SplitwiseTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        List<Split> parts = List.of(new EqualSplit("a"), new EqualSplit("b"));
        var policy = new EqualSplitStrategy();
        policy.validate(parts, 80);
        policy.calculateSplits(parts, 80);
        assert parts.get(0).getAmount() == 40;
        assert parts.get(1).getAmount() == 40;
        System.out.println("Passed — Equal sharing and conservation");
    }
}
