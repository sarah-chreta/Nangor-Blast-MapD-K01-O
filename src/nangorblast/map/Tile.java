package nangorblast.map;

import nangorblast.core.Position;
import nangorblast.core.Renderable;

// Tile = satu kotak lantai di map.
// Tile cuma ngurus lantainya aja (bisa diinjek atau nggak, licin atau nggak).
// Block yang ada di atasnya (tembok/D) disimpan terpisah di GameMap.
public class Tile implements Renderable {

    // posisi tile di grid (row, col)
    protected final Position position;
    // true = lantai bisa diinjek
    protected final boolean walkable;

    // constructor buat tile biasa, defaultnya bisa diinjek
    public Tile(Position position) {
        this(position, true);
    }

    // constructor lengkap, protected biar bisa dipakai subclass kalau perlu
    protected Tile(Position position, boolean walkable) {
        this.position = position;
        this.walkable = walkable;
    }

    public Position getPosition() {
        return position;
    }

    // cek lantainya bisa diinjek atau nggak
    // (belum ngecek ada block di atasnya, itu dicek di GameMap)
    public boolean isWalkable() {
        return walkable;
    }

    // tile biasa nggak licin
    // nanti di-override sama IceTile jadi true (contoh polymorphism)
    public boolean isSlippery() {
        return false;
    }

    // simbol buat ditampilin di layar
    @Override
    public char symbol() {
        return '.';
    }
}
