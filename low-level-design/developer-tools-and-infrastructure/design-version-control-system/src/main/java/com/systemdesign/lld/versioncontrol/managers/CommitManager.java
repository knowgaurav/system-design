package com.systemdesign.lld.versioncontrol.managers;

import com.systemdesign.lld.versioncontrol.VersionControlSystem;
import com.systemdesign.lld.versioncontrol.entities.Commit;
import com.systemdesign.lld.versioncontrol.extensions.Change;
import com.systemdesign.lld.versioncontrol.filesystem.FileSystemNode;

import java.util.List;

public record CommitManager(VersionControlSystem repository) {
    public Commit save(FileSystemNode tree, String message) {
        synchronized (repository) {
            tree.snapshot().forEach(repository::write);
            return repository.commit(message);
        }
    }

    public List<Change> diff(Commit a, Commit b) {
        return repository.changes(a.id(), b.id());
    }
}
