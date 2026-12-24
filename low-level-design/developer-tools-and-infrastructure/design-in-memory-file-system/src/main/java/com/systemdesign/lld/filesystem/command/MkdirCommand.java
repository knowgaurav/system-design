package com.systemdesign.lld.filesystem.command;

import com.systemdesign.lld.filesystem.Shell;

public final class MkdirCommand implements ICommand {
    public String execute(Shell s, String[] a) {
        s.fs().mkdirs(s.path(a[1]));
        return "";
    }
}
