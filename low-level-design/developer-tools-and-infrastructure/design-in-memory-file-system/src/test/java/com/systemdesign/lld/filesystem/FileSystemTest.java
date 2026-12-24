package com.systemdesign.lld.filesystem;

public class FileSystemTest {
    public static void main(String[] args) throws Exception {
        if (!FileSystemTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var root = new Directory("root", null);
        var note = new File("note", root);
        root.addChild(note);
        note.setContent("Hello");
        assert root.getChild("note") == note;
        assert note.getContent().equals("Hello");
        System.out.println("Passed — Directory lookup and file content");
    }
}
