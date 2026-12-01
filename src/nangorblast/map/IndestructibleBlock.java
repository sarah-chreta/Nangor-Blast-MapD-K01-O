package nangorblast.map;

import nangorblast.core.Position;

/** Indestructible Block (#): tidak bisa dihancurkan bomb apa pun (F04.2.1). */
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean isDestructible() {
        return false;
    }

    @Override
    public Block copy() {
        return new IndestructibleBlock(position);
    }

    @Override
    public char symbol() {
        return '#';
    }
}