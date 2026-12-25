package com.systemdesign.lld.versioncontrol.managers;

import com.systemdesign.lld.versioncontrol.VersionControlSystem;
import com.systemdesign.lld.versioncontrol.entities.Branch;

import java.util.List;
import java.util.Map;

public record BranchManager(VersionControlSystem repository) {
    public Branch create(String name) {
        synchronized (repository) {
            repository.branch(name);
            return new Branch(name, repository.head().id());
        }
    }

    public List<String> merge(Branch branch) {
        return repository.merge(branch.name(), Map.of());
    }
}
