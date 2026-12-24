package com.systemdesign.lld.filesystem;

public class FileSystemDemo {
    public static void main(String[] args) {
        Shell shell = new Shell();
        String[] commands = {
                "pwd",
                "mkdir /home",
                "mkdir /home/user",
                "touch /home/user/file1.txt",
                "ls -l /home",
                "cd /home/user",
                "pwd",
                "ls",
                "echo 'Hello World!' > file1.txt",
                "cat file1.txt",
                "echo 'Overwriting content' > file1.txt",
                "cat file1.txt",
                "mkdir documents",
                "cd documents",
                "pwd",
                "touch report.docx",
                "ls",
                "cd ..",
                "pwd",
                "ls -l",
                "cd /",
                "pwd",
                "ls -l",
                "cd /nonexistent/path"
        };

        for (String command : commands) {
            System.out.println("\n$ " + command);
            shell.executeCommand(command);
        }
    }
}
