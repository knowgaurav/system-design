package com.systemdesign.lld.splitwise.entities;

import com.systemdesign.lld.splitwise.exceptions.InvalidSplitException;

public record PercentageSplit(String user, long value) implements Split {
    public PercentageSplit {
        if (value < 0) {
            throw new InvalidSplitException("Negative share");
        }
    }
}
