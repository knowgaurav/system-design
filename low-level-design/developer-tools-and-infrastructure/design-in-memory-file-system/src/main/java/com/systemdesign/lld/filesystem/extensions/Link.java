package com.systemdesign.lld.filesystem.extensions;

import com.systemdesign.lld.filesystem.composite.FileSystemNode;

public final class Link extends FileSystemNode {
    private final String target;

    public Link(String owner, String target) {
        super(owner);
        this.target = target;
    }

    public String target() {
        return target;
    }
}
