package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;

import java.io.File;
import java.nio.file.Path;

/**
 * {@code Gdx.files} for tests of levels that are lists of room maps (#977): a folder of files laid over the real assets. {@code internal(path)} gives
 * the file {@code root/path} when there is one, else whatever the base gives. The handle keeps the logical path, so the room maps' relative tileset
 * paths resolve as they would in the assets.
 */
public final class OverlayFiles extends FilesOver {
    private final Path root;

    public OverlayFiles(Files base, Path root) { super(base); this.root = root; }

    /** A handle whose logical path is the asset path and whose bytes are the file at {@code real}. */
    private static final class Laid extends FileHandle {
        private final File real;
        Laid(String logical, File real) { super(logical); this.real = real; }
        @Override public File file() { return real; }
    }

    @Override public FileHandle internal(String path) {
        File real = root.resolve(path).toFile();
        return real.isFile() ? new Laid(path, real) : base.internal(path);
    }
}
