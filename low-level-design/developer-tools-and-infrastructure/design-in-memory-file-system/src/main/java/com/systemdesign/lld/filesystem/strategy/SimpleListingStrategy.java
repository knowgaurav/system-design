package com.systemdesign.lld.filesystem.strategy;

import com.systemdesign.lld.filesystem.composite.FileSystemNode;

public final class SimpleListingStrategy implements IListingStrategy {
    public String describe(String name, FileSystemNode node) {
        return name;
    }
}
