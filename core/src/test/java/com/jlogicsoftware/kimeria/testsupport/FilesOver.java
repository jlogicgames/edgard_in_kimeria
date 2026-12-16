package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;

/** {@code Gdx.files} that answers some internal paths itself and leaves the rest to {@link #base}. */
public abstract class FilesOver implements Files {
    protected final Files base;

    protected FilesOver(Files base) { this.base = base; }

    @Override public FileHandle getFileHandle(String path, FileType type) { return type == FileType.Internal ? internal(path) : base.getFileHandle(path, type); }
    @Override public FileHandle classpath(String path) { return base.classpath(path); }
    @Override public FileHandle external(String path) { return base.external(path); }
    @Override public FileHandle absolute(String path) { return base.absolute(path); }
    @Override public FileHandle local(String path) { return base.local(path); }
    @Override public String getExternalStoragePath() { return base.getExternalStoragePath(); }
    @Override public boolean isExternalStorageAvailable() { return base.isExternalStorageAvailable(); }
    @Override public String getLocalStoragePath() { return base.getLocalStoragePath(); }
    @Override public boolean isLocalStorageAvailable() { return base.isLocalStorageAvailable(); }

    /** A file at {@code path} with that text, on no disk. */
    protected static FileHandle text(String path, String text) {
        return new FileHandle(path) {
            @Override public boolean exists() { return true; }
            @Override public String readString(String charset) { return text; }
        };
    }
}
