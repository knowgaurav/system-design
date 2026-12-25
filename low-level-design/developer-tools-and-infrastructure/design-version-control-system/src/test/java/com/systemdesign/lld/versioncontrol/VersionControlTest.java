package com.systemdesign.lld.versioncontrol;

import com.systemdesign.lld.versioncontrol.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.versioncontrol.filesystem.Directory;
import com.systemdesign.lld.versioncontrol.filesystem.File;
import com.systemdesign.lld.versioncontrol.managers.BranchManager;
import com.systemdesign.lld.versioncontrol.managers.CommitManager;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class VersionControlTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("branchIsolation", VersionControlTest::branchIsolation);
        run("protectLocalEdits", VersionControlTest::protectLocalEdits);
        run("addedAndRemovedFiles", VersionControlTest::addedAndRemovedFiles);
        run("threeWay", VersionControlTest::threeWay);
        run("deletionMerge", VersionControlTest::deletionMerge);
        run("commitRace", ConcurrencyDemo::commitRace);
        run("commitDirectory", VersionControlTest::commitDirectory);
        System.out.printf("Results: %d passed, %d failed%n", passed, failed);
        if (failed != 0) {
            throw new AssertionError(failed + " test(s) failed");
        }
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (AssertionError | RuntimeException failure) {
            failed++;
            System.err.println("  [FAIL] " + name);
            failure.printStackTrace();
        }
    }

    private static void branchIsolation() {
        var repo = new VersionControlSystem();
        repo.write("file", "a");
        var first = repo.commit("Add file");
        repo.branch("draft");
        repo.checkout("draft");
        repo.write("file", "b");
        var second = repo.commit("Edit file");
        if (!(repo.diff(first.id(), second.id()).equals(List.of("file")))) {
            throw new AssertionError("repo.diff(first.id(),second.id()).equals(List.of(\"file\"))");
        }
        repo.checkout("main");
        if (!(repo.head().equals(first) && repo.history().size() == 2)) {
            throw new AssertionError("repo.head().equals(first)&&repo.history().size()==2");
        }
        assertThrows(UnsupportedOperationException.class, () -> first.files().put("x", "y"));
    }

    private static void protectLocalEdits() {
        var repo = new VersionControlSystem();
        repo.branch("topic");
        repo.write("x", "1");
        assertThrows(IllegalStateException.class, () -> repo.checkout("topic"));
        repo.remove("x");
        if (!(!repo.dirty())) {
            throw new AssertionError("!repo.dirty()");
        }
        assertThrows(IllegalStateException.class, () -> repo.commit("Empty"));
    }

    private static void addedAndRemovedFiles() {
        var repo = new VersionControlSystem();
        repo.write("z", "one");
        var first = repo.commit("Add z");
        repo.remove("z");
        repo.write("a", "two");
        var second = repo.commit("Replace z");
        if (!(repo.diff(first.id(), second.id()).equals(List.of("a", "z")))) {
            throw new AssertionError(
                    "repo.diff(first.id(),second.id()).equals(List.of(\"a\",\"z\"))");
        }
        if (!(second.parent() == first.id())) {
            throw new AssertionError("second.parent()==first.id()");
        }
    }

    private static void assertThrows(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw new AssertionError("Expected " + type.getSimpleName(), error);
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void threeWay() {
        var r = new VersionControlSystem();
        r.write("a", "base");
        r.commit("base");
        r.tag("v1");
        r.branch("side");
        r.checkout("side");
        r.write("a", "theirs");
        r.commit("remote");
        r.checkout("main");
        r.write("a", "ours");
        r.commit("local");
        check(
                r.merge("side", Map.of()).equals(List.of("a")) && !r.dirty(),
                "r.merge(\"side\",Map.of()).equals(List.of(\"a\"))&&!r.dirty()");
        r.merge("side", Map.of("a", Optional.of("both")));
        check(
                r.head().files().get("a").equals("both")
                        && r.release("v1").files().get("a").equals("base"),
                "r.head().files().get(\"a\").equals(\"both\")&&r.release(\"v1\").files().get(\"a\").equals(\"base\")");
    }

    private static void deletionMerge() {
        var r = new VersionControlSystem();
        r.write("x", "base");
        r.commit("base");
        r.branch("side");
        r.checkout("side");
        r.remove("x");
        r.commit("remove");
        r.checkout("main");
        r.write("y", "local");
        r.commit("local");
        r.merge("side", Map.of());
        check(
                r.head().files().equals(Map.of("y", "local")),
                "r.head().files().equals(Map.of(\"y\",\"local\"))");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void commitDirectory() {
        var repo = new VersionControlSystem();
        var revisions = new CommitManager(repo);
        var branches = new BranchManager(repo);
        var first = revisions.save(new Directory("src", List.of(new File("a", "v1"))), "first");
        var branch = branches.create("feature");
        repo.checkout(branch.name());
        var second = revisions.save(new Directory("src", List.of(new File("a", "v2"))), "second");
        check(revisions.diff(first, second).size() == 1, "revisions.diff(first,second).size()==1");
        check(
                first.files().get("src/a").equals("v1") && second.files().get("src/a").equals("v2"),
                "first.files().get(\"src/a\").equals(\"v1\")&&second.files().get(\"src/a\").equals(\"v2\")");
    }
}
