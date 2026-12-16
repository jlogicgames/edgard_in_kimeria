package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.files.FileHandle;

/**
 * {@code Gdx.files} with the level fixtures of {@code src/test/resources/tiles} (D286). The game loads every level from its list. A fixture of several
 * rooms ships one, {@code <name>.level} and {@code <name>/<room>.tmx}; one of a single room is only its map, {@code <name>.tmx}, with the room named after
 * the file, and gets here the list {@code room <name>} and the place the game looks for that room. A fixture without a backdrop gets an empty one.
 */
public final class FixtureFiles extends FilesOver {
    private static final String TILES = "tiles/", MAP = ".tmx", LIST = ".level", BACKDROP = "/backdrop.tmx",
        EMPTY = "<?xml version=\"1.0\"?><map width=\"40\" height=\"23\" tilewidth=\"16\" tileheight=\"16\"></map>";

    public FixtureFiles(Files base) { super(base); }

    @Override public FileHandle internal(String path) {
        FileHandle asked = base.internal(path);
        if (!path.startsWith(TILES) || asked.exists()) return asked;
        if (path.endsWith(LIST)) {
            String name = path.substring(TILES.length(), path.length() - LIST.length());
            return base.internal(TILES + name + MAP).exists() ? text(path, "room " + name) : asked;
        }
        if (path.endsWith(BACKDROP)) return text(path, EMPTY);
        FileHandle alone = base.internal(TILES + path.substring(path.lastIndexOf('/') + 1));
        return path.endsWith(MAP) && alone.exists() ? text(path, alone.readString("UTF-8")) : asked;
    }
}
