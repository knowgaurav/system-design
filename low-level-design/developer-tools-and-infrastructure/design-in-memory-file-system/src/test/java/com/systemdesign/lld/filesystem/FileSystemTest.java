package com.systemdesign.lld.filesystem;

import com.systemdesign.lld.filesystem.concurrency.ConcurrencyDemo;
import com.systemdesign.lld.filesystem.strategy.DetailedListingStrategy;

import java.util.List;
import java.util.regex.Pattern;

public final class FileSystemTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        run("nestedFiles", FileSystemTest::nestedFiles);
        run("pathValidation", FileSystemTest::pathValidation);
        run("directoryRemoval", FileSystemTest::directoryRemoval);
        run("permissionThroughLink", FileSystemTest::permissionThroughLink);
        run("moveAndSearch", FileSystemTest::moveAndSearch);
        run("parallelAppend", ConcurrencyDemo::parallelAppend);
        run("ownerListing", FileSystemTest::ownerListing);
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

    private static void nestedFiles() {
        var fs = new FileSystem();
        fs.mkdirs("/home/a");
        fs.append("/home/a/z", "ab");
        fs.append("/home/a/z", "c");
        fs.mkdirs("/home/a/b");
        if (!(fs.read("/home/a/z").equals("abc"))) {
            throw new AssertionError("fs.read(\"/home/a/z\").equals(\"abc\")");
        }
        if (!(fs.list("/home/a").equals(List.of("b", "z")))) {
            throw new AssertionError("fs.list(\"/home/a\").equals(List.of(\"b\",\"z\"))");
        }
        assertThrows(IllegalStateException.class, () -> fs.delete("/home/a"));
        if (!(fs.delete("/home/a/z"))) {
            throw new AssertionError("fs.delete(\"/home/a/z\")");
        }
    }

    private static void pathValidation() {
        var fs = new FileSystem();
        fs.append("/a", "text");
        assertThrows(IllegalArgumentException.class, () -> fs.mkdirs("/a/b"));
        assertThrows(IllegalArgumentException.class, () -> fs.read("/../a"));
        assertThrows(IllegalArgumentException.class, () -> fs.delete("/"));
    }

    private static void directoryRemoval() {
        var fs = new FileSystem();
        fs.mkdirs("/a/b");
        fs.mkdirs("/a/b");
        assertThrows(IllegalArgumentException.class, () -> fs.append("/a/b", "text"));
        if (!(fs.delete("/a/b") && fs.delete("/a") && fs.list("/").isEmpty())) {
            throw new AssertionError(
                    "fs.delete(\"/a/b\")&&fs.delete(\"/a\")&&fs.list(\"/\").isEmpty()");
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

    private static void permissionThroughLink() {
        var fs = new FileSystem();
        fs.mkdirs("/team");
        fs.permissions("/team", "root", true, true);
        fs.append("/team/x", "text", "A");
        fs.permissions("/team/x", "A", false, false);
        fs.link("/link", "/team/x", "root");
        assertThrows(IllegalArgumentException.class, () -> fs.read("/link", "B"));
        check(fs.read("/link", "A").equals("text"), "fs.read(\"/link\",\"A\").equals(\"text\")");
    }

    private static void moveAndSearch() {
        var fs = new FileSystem();
        fs.mkdirs("/a/b");
        fs.append("/a/n", "test");
        fs.move("/a/n", "/a/b/notes", "root");
        check(
                fs.find("/", "root", Pattern.compile("no.*")).equals(List.of("/a/b/notes")),
                "fs.find(\"/\",\"root\",Pattern.compile(\"no.*\")).equals(List.of(\"/a/b/notes\"))");
        assertThrows(IllegalArgumentException.class, () -> fs.move("/a", "/a/b/a", "root"));
        fs.link("/one", "/two", "root");
        fs.link("/two", "/one", "root");
        assertThrows(IllegalStateException.class, () -> fs.read("/one"));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void ownerListing() {
        var fs = new FileSystem();
        fs.mkdirs("/docs");
        fs.append("/docs/plan", "one");
        check(
                fs.list("/docs", "root", new DetailedListingStrategy())
                        .equals(List.of("File root plan")),
                "fs.list(\"/docs\",\"root\",new DetailedListingStrategy()).equals(List.of(\"File"
                    + " root plan\"))");
    }
}
