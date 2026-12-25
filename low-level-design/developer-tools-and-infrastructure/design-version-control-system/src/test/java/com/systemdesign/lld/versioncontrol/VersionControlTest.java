package com.systemdesign.lld.versioncontrol;

public class VersionControlTest {
    public static void main(String[] args) throws Exception {
        if (!VersionControlTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with -ea");
        var file = new File("notes", "first");
        var saved = (File) file.clone();
        file.setContent("second");
        assert saved.getContent().equals("first");
        assert file.getContent().equals("second");
        System.out.println("Passed — Independent file snapshots");
    }
}
