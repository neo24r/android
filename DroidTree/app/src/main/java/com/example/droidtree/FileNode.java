package com.example.droidtree;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FileNode {
    public String name;
    public String path;
    public boolean isDirectory;
    public long size;
    public List<FileNode> children;

    public FileNode(File file) {
        this.name = file.getName();
        this.path = file.getAbsolutePath();
        this.isDirectory = file.isDirectory();
        this.size = 0;
        this.children = new ArrayList<>();
    }
}