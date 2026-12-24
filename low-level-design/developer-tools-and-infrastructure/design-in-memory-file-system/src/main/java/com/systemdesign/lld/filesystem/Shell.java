package com.systemdesign.lld.filesystem;

import java.util.Arrays;

class Shell {
    private final FileSystem fs;

    public Shell() {
        this.fs = FileSystem.getInstance();
    }

    public void executeCommand(String input) {
        String[] parts = input.trim().split("\\s+");
        String commandName = parts[0];

        Command command;

        try {
            command = switch (commandName) {
                case "mkdir" -> new MkdirCommand(fs, parts[1]);
                case "touch" -> new TouchCommand(fs, parts[1]);
                case "cd" -> new CdCommand(fs, parts[1]);
                case "ls" -> new LsCommand(fs, getPathArgumentForLs(parts), getListingStrategy(parts));
                case "pwd" -> new PwdCommand(fs);
                case "cat" -> new CatCommand(fs, parts[1]);
                case "echo" -> new EchoCommand(fs, getEchoContent(input), getEchoFilePath(parts));
                default -> () -> System.err.println("Error: Unknown command '" + commandName + "'.");
            };
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("Error: Missing argument for command '" + commandName + "'.");
            command = () -> {};
        }

        command.execute();
    }

    private ListingStrategy getListingStrategy(String[] args) {
        if (Arrays.asList(args).contains("-l")) {
            return new DetailedListingStrategy();
        }
        return new SimpleListingStrategy();
    }

    private String getPathArgumentForLs(String[] parts) {

        return Arrays.stream(parts)
                .skip(1)
                .filter(part -> !part.startsWith("-"))
                .findFirst()
                .orElse(null);
    }

    private String getEchoContent(String input) {

        try {
            return input.substring(input.indexOf("'") + 1, input.lastIndexOf("'"));
        } catch (Exception e) {
            return "";
        }
    }

    private String getEchoFilePath(String[] parts) {

        for (int i = 0; i < parts.length; i++) {
            if (">".equals(parts[i]) && i + 1 < parts.length) {
                return parts[i+1];
            }
        }
        return "";
    }
}
