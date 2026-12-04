package nangorblast.entity;

import nangorblast.core.Position;

// Sumbu 3 detik, jangkauan ikut blastRange player.
public final class NormalBomb extends Bomb {

    public static final double FUSE = 3.0;

    public NormalBomb(Position position, Player owner, int blastRange) {
        super(position, owner, blastRange, FUSE);
    }

    @Override public BombType getType()    { return BombType.NORMAL; }
    @Override public int getBossDamage()   { return 1; }
    @Override public double getTotalFuse() { return FUSE; }
}

