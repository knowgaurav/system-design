package com.systemdesign.lld.splitwise.entities;

import com.systemdesign.lld.splitwise.exceptions.InvalidSplitException;

public record EqualSplit(String user, long value) implements Split {
    public EqualSplit {
        if (value < 0) {
            throw new InvalidSplitException("Negative share");
        }
    }
}
