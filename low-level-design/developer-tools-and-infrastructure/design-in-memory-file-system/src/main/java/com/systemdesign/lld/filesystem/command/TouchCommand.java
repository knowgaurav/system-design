package com.systemdesign.lld.filesystem.command;

import com.systemdesign.lld.filesystem.Shell;

public final class TouchCommand implements ICommand {
    public String execute(Shell s, String[] a) {
        s.fs().append(s.path(a[1]), "");
        return "";
    }
}
