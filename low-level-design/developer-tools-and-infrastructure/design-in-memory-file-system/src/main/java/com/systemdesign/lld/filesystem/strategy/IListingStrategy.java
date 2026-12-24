package com.systemdesign.lld.filesystem.strategy;

import com.systemdesign.lld.filesystem.composite.FileSystemNode;

@FunctionalInterface
public interface IListingStrategy {
    String describe(String name, FileSystemNode node);
}
