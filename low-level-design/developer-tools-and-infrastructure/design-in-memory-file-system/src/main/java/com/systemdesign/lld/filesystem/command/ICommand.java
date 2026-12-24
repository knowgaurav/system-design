package com.systemdesign.lld.filesystem.command;

import com.systemdesign.lld.filesystem.Shell;

@FunctionalInterface
public interface ICommand {
    String execute(Shell shell, String[] args);
}
