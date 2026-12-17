package com.systemdesign.lld.splitwise.entities;

import com.systemdesign.lld.splitwise.exceptions.InvalidSplitException;

public record ExactSplit(String user, long value) implements Split {
    public ExactSplit {
        if (value < 0) {
            throw new InvalidSplitException("Negative share");
        }
    }
}
