package nangorblast.map;

import nangorblast.core.Position;
import nangorblast.core.Renderable;

/**
 * Satu petak lantai pada map. Tile hanya menyimpan sifat lantainya
 * (bisa dilalui atau tidak, licin atau tidak). Block yang berdiri di atas
 * tile disimpan terpisah di {@link GameMap}.
 */
public class Tile implements Renderable {
    protected final Position position;
    protected final boolean walkable;

    public Tile(Position position) {
        this(position, true);
    }

    protected Tile(Position position, boolean walkable) {
        this.position = position;
        this.walkable = walkable;
    }

    public Position getPosition() {
        return position;
    }

    /** Apakah lantai ini bisa dipijak (belum memperhitungkan block). */
    public boolean isWalkable() {
        return walkable;
    }

    /** Tile biasa tidak licin. Di-override oleh {@link IceTile}. */
    public boolean isSlippery() {
        return false;
    }

    @Override
    public char symbol() {
        return '.';
    }
}