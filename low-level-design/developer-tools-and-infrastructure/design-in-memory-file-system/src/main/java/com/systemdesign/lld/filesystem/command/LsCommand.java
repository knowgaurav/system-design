package com.systemdesign.lld.filesystem.command;

import com.systemdesign.lld.filesystem.Shell;

public final class LsCommand implements ICommand {
    public String execute(Shell s, String[] a) {
        return s.fs().list(s.cwd()).toString();
    }
}
