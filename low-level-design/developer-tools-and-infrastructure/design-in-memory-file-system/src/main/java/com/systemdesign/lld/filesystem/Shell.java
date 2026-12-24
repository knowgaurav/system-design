package com.systemdesign.lld.filesystem;

import com.systemdesign.lld.filesystem.command.CatCommand;
import com.systemdesign.lld.filesystem.command.CdCommand;
import com.systemdesign.lld.filesystem.command.EchoCommand;
import com.systemdesign.lld.filesystem.command.ICommand;
import com.systemdesign.lld.filesystem.command.LsCommand;
import com.systemdesign.lld.filesystem.command.MkdirCommand;
import com.systemdesign.lld.filesystem.command.PwdCommand;
import com.systemdesign.lld.filesystem.command.TouchCommand;

import java.util.Map;

public final class Shell {
    private final FileSystem fs;
    private String cwd = "/";
    private final Map<String, ICommand> commands =
            Map.of(
                    "cat",
                    new CatCommand(),
                    "cd",
                    new CdCommand(),
                    "echo",
                    new EchoCommand(),
                    "ls",
                    new LsCommand(),
                    "mkdir",
                    new MkdirCommand(),
                    "pwd",
                    new PwdCommand(),
                    "touch",
                    new TouchCommand());

    public Shell(FileSystem fs) {
        this.fs = fs;
    }

    public FileSystem fs() {
        return fs;
    }

    public String cwd() {
        return cwd;
    }

    public void cd(String path) {
        fs.list(path);
        cwd = path;
    }

    public String path(String name) {
        return name.startsWith("/") ? name : (cwd.equals("/") ? "" : cwd) + "/" + name;
    }

    public String run(String input) {
        String[] args = input.strip().split("\\s+", 3);
        var command = commands.get(args[0]);
        if (command == null) {
            throw new IllegalArgumentException("Unknown command");
        }
        return command.execute(this, args);
    }
}
