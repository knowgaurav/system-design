package com.systemdesign.lld.filesystem.command;

import com.systemdesign.lld.filesystem.Shell;

public final class CdCommand implements ICommand {
    public String execute(Shell s, String[] a) {
        s.cd(s.path(a[1]));
        return s.cwd();
    }
}
