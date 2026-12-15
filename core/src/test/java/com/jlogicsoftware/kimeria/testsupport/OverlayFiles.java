package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;

import java.io.File;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * {@code Gdx.files} for tests of the room-map layout (#977): a folder of files laid over the real assets. {@code internal(path)} gives
 * the file {@code root/path} when there is one, a file that does not exist for a path that was {@link #hide hidden} (a level's single
 * map, which must not exist next to its room maps), and whatever the base gives otherwise. The handle keeps the logical path, so the
 * loader's relative paths (the room maps' tilesets) resolve as they would in the assets.
 */
public final class OverlayFiles implements Files {
    private final Files base;
    private final Path root;
    private final Set<String> hidden = new HashSet<>();

    public OverlayFiles(Files base, Path root) { this.base = base; this.root = root; }

    public OverlayFiles hide(String path) { hidden.add(path); return this; }

    /** A handle whose logical path is the asset path and whose bytes are the file at {@code real}. */
    private static final class Laid extends FileHandle {
        private final File real;
        Laid(String logical, File real) { super(logical); this.real = real; }
        @Override public File file() { return real; }
    }

    @Override public FileHandle internal(String path) {
        if (hidden.contains(path)) return new Laid(path, root.resolve("(hidden)").toFile());
        File real = root.resolve(path).toFile();
        return real.isFile() ? new Laid(path, real) : base.internal(path);
    }

    @Override public FileHandle getFileHandle(String path, FileType type) { return type == FileType.Internal ? internal(path) : base.getFileHandle(path, type); }
    @Override public FileHandle classpath(String path) { return base.classpath(path); }
    @Override public FileHandle external(String path) { return base.external(path); }
    @Override public FileHandle absolute(String path) { return base.absolute(path); }
    @Override public FileHandle local(String path) { return base.local(path); }
    @Override public String getExternalStoragePath() { return base.getExternalStoragePath(); }
    @Override public boolean isExternalStorageAvailable() { return base.isExternalStorageAvailable(); }
    @Override public String getLocalStoragePath() { return base.getLocalStoragePath(); }
    @Override public boolean isLocalStorageAvailable() { return base.isLocalStorageAvailable(); }
}
