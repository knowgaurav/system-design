package com.systemdesign.lld.filesystem;

import java.util.regex.Pattern;

public final class FileSystemDemo {
    public static void main(String[] args) throws Exception {
        var fs = new FileSystem();
        var shell = new Shell(fs);
        shell.run("mkdir docs");
        shell.run("cd docs");
        shell.run("echo notes hello world");
        System.out.println(shell.run("cat notes"));
        System.out.println(fs.find("/", "root", Pattern.compile("no.*")));
    }
}
