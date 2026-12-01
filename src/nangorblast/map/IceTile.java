package nangorblast.map;

import nangorblast.core.Position;

/**
 * Ice Tile (mekanisme khusus White Glacier, F07.3.4).
 * Player yang masuk ke tile ini terus meluncur searah gerak terakhirnya.
 * Perhitungan posisi berhentinya ada di {@link GameMap#getSlideEnd}.
 */
public class IceTile extends Tile {

    public IceTile(Position position) {
        super(position);
    }

    @Override
    public boolean isSlippery() {
        return true;
    }

    @Override
    public char symbol() {
        return 'I';
    }
}