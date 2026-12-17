package com.systemdesign.lld.splitwise;

import java.util.List;

interface SplitStrategy {
    void validate(List<Split> splits, double totalAmount);
    void calculateSplits(List<Split> splits, double totalAmount);
}
