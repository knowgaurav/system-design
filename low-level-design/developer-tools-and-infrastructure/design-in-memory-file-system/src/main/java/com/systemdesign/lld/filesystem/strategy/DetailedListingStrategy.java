package com.systemdesign.lld.filesystem.strategy;

import com.systemdesign.lld.filesystem.composite.FileSystemNode;

public final class DetailedListingStrategy implements IListingStrategy {
    public String describe(String name, FileSystemNode node) {
        return node.getClass().getSimpleName() + " " + node.owner() + " " + name;
    }
}
