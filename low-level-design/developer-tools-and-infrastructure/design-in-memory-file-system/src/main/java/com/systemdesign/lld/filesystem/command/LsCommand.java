package com.systemdesign.lld.filesystem;

class LsCommand implements Command {
    private final FileSystem fs;
    private final String path;
    private final ListingStrategy strategy;

    public LsCommand(FileSystem fs, String path, ListingStrategy strategy) {
        this.fs = fs;
        this.path = path;
        this.strategy = strategy;
    }

    @Override
    public void execute() {
        if (path == null) {
            fs.listContents(strategy);
        } else {
            fs.listContents(path, strategy);
        }
    }
}
