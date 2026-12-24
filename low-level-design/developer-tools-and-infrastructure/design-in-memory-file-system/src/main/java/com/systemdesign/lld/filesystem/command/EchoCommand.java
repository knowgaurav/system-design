package com.systemdesign.lld.filesystem;

class EchoCommand implements Command {
    private final FileSystem fs;
    private final String content;
    private final String filePath;

    public EchoCommand(FileSystem fs, String content, String filePath) {
        this.fs = fs;
        this.content = content;
        this.filePath = filePath;
    }

    @Override
    public void execute() {

        fs.writeToFile(filePath, content);
    }
}
