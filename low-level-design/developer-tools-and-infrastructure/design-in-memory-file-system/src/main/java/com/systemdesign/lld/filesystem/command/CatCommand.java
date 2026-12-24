package com.systemdesign.lld.filesystem.command;

import com.systemdesign.lld.filesystem.Shell;

public final class CatCommand implements ICommand {
    public String execute(Shell s, String[] a) {
        return s.fs().read(s.path(a[1]));
    }
}
