package com.systemdesign.lld.filesystem.composite;

public abstract class FileSystemNode {
    private final String owner;
    private boolean read = true, write;

    protected FileSystemNode(String owner) {
        if (owner.isBlank()) {
            throw new IllegalArgumentException();
        }
        this.owner = owner;
    }

    public String owner() {
        return owner;
    }

    public void permissions(String user, boolean r, boolean w) {
        if (!owner.equals(user) && !"root".equals(user)) {
            throw new IllegalArgumentException("Not owner");
        }
        read = r;
        write = w;
    }

    public boolean allowed(String user, boolean change) {
        return "root".equals(user) || owner.equals(user) || (change ? write : read);
    }

    public void require(String user, boolean change) {
        if (!allowed(user, change)) {
            throw new IllegalArgumentException("Permission denied");
        }
    }
}
