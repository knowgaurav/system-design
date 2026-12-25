package com.systemdesign.lld.versioncontrol;

import java.util.Map;

public final class VersionControlSystemDemo {
    public static void main(String[] args) throws Exception {
        var repo = new VersionControlSystem();
        repo.branch("topic");
        repo.checkout("topic");
        repo.write("main.txt", "release");
        repo.commit("Update");
        repo.checkout("main");
        repo.merge("topic", Map.of());
        repo.tag("v1");
        System.out.println(repo.changes(0, repo.release("v1").id()));
    }
}
