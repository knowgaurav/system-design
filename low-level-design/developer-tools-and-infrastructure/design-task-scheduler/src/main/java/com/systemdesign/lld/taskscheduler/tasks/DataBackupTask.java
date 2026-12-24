package com.systemdesign.lld.taskscheduler.tasks;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public record DataBackupTask(Path from, Path to) implements Task {
    public String description() {
        return "Backup " + from.getFileName();
    }

    public void run() {
        try {
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
