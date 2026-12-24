package com.systemdesign.lld.filesystem.composite;

public final class File extends FileSystemNode {
    private final StringBuilder text = new StringBuilder();

    public File(String owner) {
        super(owner);
    }

    public String text() {
        return text.toString();
    }

    public void append(String data) {
        text.append(data);
    }
}
